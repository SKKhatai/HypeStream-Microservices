package com.hypestream.order.controller;

import com.hypestream.order.client.InventoryClient;
import com.hypestream.order.client.InventoryClient.ProductSnapshot;
import com.hypestream.order.event.OrderPlacedEvent;
import com.hypestream.order.model.Order;
import com.hypestream.order.model.OrderStatus;
import com.hypestream.order.producer.OrderProducer;
import com.hypestream.order.repository.OrderRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderRepository orderRepository;
    private final OrderProducer orderProducer;
    private final InventoryClient inventoryClient;

    /**
     * GET endpoint to view orders placed by the authenticated user (or all orders only for ADMIN without X-User-Id).
     * Path: GET /api/v1/orders
     */
    @GetMapping
    public List<Order> getAllOrders(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        if (userId != null) {
            return orderRepository.findByUserId(userId);
        }
        if (isAdmin(userRole)) {
            return orderRepository.findAll();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User authentication header X-User-Id is required");
    }

    /**
     * Retrieves a single order by ID, enforcing ownership unless caller has ADMIN role.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrderById(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole) {
        boolean admin = isAdmin(userRole);
        if (userId == null && !admin) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User authentication header X-User-Id is required");
        }

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (!admin && !userId.equals(order.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this order");
        }
        return ResponseEntity.ok(order);
    }

    /**
     * POST endpoint to place a new order using live catalog pricing from inventory-service.
     * Path: POST /api/v1/orders
     */
    @PostMapping
    public ResponseEntity<Order> placeOrder(
            @Valid @RequestBody OrderRequest orderRequest,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User authentication header X-User-Id is required");
        }

        ProductSnapshot product = inventoryClient.getProductById(orderRequest.getProductId());
        BigDecimal totalPrice = product.price().multiply(BigDecimal.valueOf(orderRequest.getQuantity()));

        Order order = Order.builder()
                .userId(userId)
                .productId(orderRequest.getProductId())
                .quantity(orderRequest.getQuantity())
                .selectedSize(orderRequest.getSelectedSize())
                .selectedColor(orderRequest.getSelectedColor())
                .totalPrice(totalPrice)
                .status(OrderStatus.PENDING)
                .build();
        Order savedOrder = orderRepository.save(order);

        // Publishes the OrderPlacedEvent to Kafka for asynchronous inventory reservation and payment.
        orderProducer.sendOrderPlacedEvent(OrderPlacedEvent.builder()
                .orderId(savedOrder.getId())
                .userId(savedOrder.getUserId())
                .productId(savedOrder.getProductId())
                .quantity(savedOrder.getQuantity())
                .amount(savedOrder.getTotalPrice())
                .build());

        return new ResponseEntity<>(savedOrder, HttpStatus.CREATED);
    }

    private boolean isAdmin(String userRole) {
        return "ADMIN".equalsIgnoreCase(userRole);
    }

    /**
     * Request DTO validating productId, positive quantity, and optional size/color selection.
     */
    @lombok.Data
    public static class OrderRequest {
        @NotNull(message = "productId is required")
        @Positive(message = "productId must be positive")
        private Long productId;

        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1")
        @Max(value = 10, message = "quantity cannot exceed 10 per order")
        private Integer quantity;

        @Size(max = 40, message = "selectedSize must be at most 40 characters")
        private String selectedSize;

        @Size(max = 80, message = "selectedColor must be at most 80 characters")
        private String selectedColor;
    }
}
