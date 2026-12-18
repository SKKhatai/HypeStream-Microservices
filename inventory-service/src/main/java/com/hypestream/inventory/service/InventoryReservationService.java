package com.hypestream.inventory.service;

import com.hypestream.inventory.event.OrderPlacedEvent;
import com.hypestream.inventory.model.Product;
import com.hypestream.inventory.model.StockReservation;
import com.hypestream.inventory.repository.ProductRepository;
import com.hypestream.inventory.repository.StockReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryReservationService {

    public static final String STATUS_RESERVED = "RESERVED";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_RELEASED = "RELEASED";

    private final ProductRepository productRepository;
    private final StockReservationRepository stockReservationRepository;

    /**
     * Represents the outcome of a stock reservation attempt and whether it was a duplicate event.
     */
    public record ReservationResult(String status, boolean duplicate) {}

    /**
     * Atomically checks idempotency, validates and deducts stock using optimistic locking,
     * and persists the reservation outcome in a single database transaction.
     */
    @Transactional
    public ReservationResult reserveStock(OrderPlacedEvent event) {
        if (event.getOrderId() == null) {
            log.error("Received OrderPlacedEvent with null orderId.");
            return new ReservationResult(STATUS_FAILED, false);
        }

        Optional<StockReservation> existing = stockReservationRepository.findById(event.getOrderId());
        if (existing.isPresent()) {
            log.info("Duplicate OrderPlacedEvent for order ID: {}. Returning saved status: {}",
                    event.getOrderId(), existing.get().getStatus());
            return new ReservationResult(existing.get().getStatus(), true);
        }

        String status = processStockDeduction(event);

        StockReservation reservation = StockReservation.builder()
                .orderId(event.getOrderId())
                .productId(event.getProductId() != null ? event.getProductId() : -1L)
                .quantity(event.getQuantity() != null ? event.getQuantity() : 0)
                .status(status)
                .build();
        stockReservationRepository.save(reservation);

        return new ReservationResult(status, false);
    }

    /**
     * Fetches the already-recorded reservation status for an order if one exists.
     */
    @Transactional(readOnly = true)
    public Optional<String> findRecordedStatus(Long orderId) {
        return stockReservationRepository.findById(orderId).map(StockReservation::getStatus);
    }

    /**
     * Compensating transaction that restores reserved stock when downstream payment fails.
     * Returns true only when a RESERVED record was actively rolled back.
     */
    @Transactional
    public boolean releaseStock(Long orderId) {
        if (orderId == null) {
            return false;
        }

        Optional<StockReservation> reservationOpt = stockReservationRepository.findById(orderId);
        if (reservationOpt.isEmpty()) {
            log.warn("No stock reservation found for order ID: {}. Skipping stock release.", orderId);
            return false;
        }

        StockReservation reservation = reservationOpt.get();
        if (!STATUS_RESERVED.equals(reservation.getStatus())) {
            log.info("Stock reservation for order ID {} is already in status '{}'. Skipping release.",
                    orderId, reservation.getStatus());
            return false;
        }

        Optional<Product> productOpt = productRepository.findById(reservation.getProductId());
        if (productOpt.isEmpty()) {
            log.error("Product ID {} not found while releasing stock for order ID {}.",
                    reservation.getProductId(), orderId);
            return false;
        }

        Product product = productOpt.get();
        product.setStock(product.getStock() + reservation.getQuantity());
        // Flush immediately so @Version conflicts trigger optimistic lock retry cleanly.
        productRepository.saveAndFlush(product);

        reservation.setStatus(STATUS_RELEASED);
        stockReservationRepository.save(reservation);

        log.info("Compensating rollback complete: released {} pairs back to '{}' (ID: {}). Restored stock: {}",
                reservation.getQuantity(), product.getName(), product.getId(), product.getStock());
        return true;
    }

    private String processStockDeduction(OrderPlacedEvent event) {
        if (event.getProductId() == null || event.getQuantity() == null || event.getQuantity() <= 0) {
            log.warn("Invalid product or quantity in OrderPlacedEvent for order ID: {}", event.getOrderId());
            return STATUS_FAILED;
        }

        Optional<Product> productOpt = productRepository.findById(event.getProductId());
        if (productOpt.isEmpty()) {
            log.error("Product with ID {} not found in inventory catalog!", event.getProductId());
            return STATUS_FAILED;
        }

        Product product = productOpt.get();
        if (product.getStock() < event.getQuantity()) {
            log.warn("Insufficient stock for product '{}' (ID: {}). Available: {}, Requested: {}",
                    product.getName(), product.getId(), product.getStock(), event.getQuantity());
            return STATUS_FAILED;
        }

        product.setStock(product.getStock() - event.getQuantity());
        // Flush immediately so any optimistic lock @Version conflict triggers rollback inside this transaction.
        productRepository.saveAndFlush(product);

        log.info("Successfully deducted {} pairs of '{}' (ID: {}). Remaining stock: {}",
                event.getQuantity(), product.getName(), product.getId(), product.getStock());
        return STATUS_RESERVED;
    }
}
