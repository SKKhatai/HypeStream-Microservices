package com.hypestream.order.controller;

import com.hypestream.order.client.InventoryClient;
import com.hypestream.order.client.InventoryClient.ProductSnapshot;
import com.hypestream.order.controller.OrderController.OrderRequest;
import com.hypestream.order.model.Order;
import com.hypestream.order.model.OrderStatus;
import com.hypestream.order.producer.OrderProducer;
import com.hypestream.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderProducer orderProducer;

    @Mock
    private InventoryClient inventoryClient;

    @InjectMocks
    private OrderController controller;

    @Test
    void placeOrder_usesRealCatalogPriceAndSavesUserId() {
        OrderRequest request = new OrderRequest();
        request.setProductId(1L);
        request.setQuantity(2);
        request.setSelectedSize("US 9");
        request.setSelectedColor("Chicago Red / Black");

        when(inventoryClient.getProductById(1L))
                .thenReturn(new ProductSnapshot(1L, "Air Jordan 1 Retro High", "AJ1-RETRO-001", new BigDecimal("180.00"), 100));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(55L);
            return o;
        });

        ResponseEntity<Order> response = controller.placeOrder(request, 7L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(7L, response.getBody().getUserId());
        assertEquals("US 9", response.getBody().getSelectedSize());
        assertEquals("Chicago Red / Black", response.getBody().getSelectedColor());
        assertEquals(new BigDecimal("360.00"), response.getBody().getTotalPrice());
        assertEquals(OrderStatus.PENDING, response.getBody().getStatus());
        verify(orderProducer).sendOrderPlacedEvent(any());
    }

    @Test
    void getAllOrders_filtersByUserIdWhenHeaderPresent() {
        List<Order> userOrders = List.of(Order.builder().id(55L).userId(7L).build());
        when(orderRepository.findByUserId(7L)).thenReturn(userOrders);

        List<Order> result = controller.getAllOrders(7L);

        assertEquals(1, result.size());
        verify(orderRepository).findByUserId(7L);
        verify(orderRepository, never()).findAll();
    }

    @Test
    void getOrderById_returnsOrderForOwner() {
        Order order = Order.builder().id(55L).userId(7L).status(OrderStatus.CONFIRMED).build();
        when(orderRepository.findById(55L)).thenReturn(Optional.of(order));

        ResponseEntity<Order> response = controller.getOrderById(55L, 7L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(55L, response.getBody().getId());
    }

    @Test
    void getOrderById_throwsForbiddenForDifferentUser() {
        Order order = Order.builder().id(55L).userId(7L).status(OrderStatus.CONFIRMED).build();
        when(orderRepository.findById(55L)).thenReturn(Optional.of(order));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getOrderById(55L, 99L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}
