package com.hypestream.inventory.consumer;

import com.hypestream.inventory.event.InventoryReservedEvent;
import com.hypestream.inventory.event.OrderPlacedEvent;
import com.hypestream.inventory.producer.InventoryProducer;
import com.hypestream.inventory.service.InventoryReservationService;
import com.hypestream.inventory.service.InventoryReservationService.ReservationResult;
import com.hypestream.inventory.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderConsumer {

    private static final int MAX_LOCK_RETRIES = 3;

    private final InventoryReservationService reservationService;
    private final ProductService productService;
    private final InventoryProducer inventoryProducer;

    /**
     * Kafka listener that consumes order events, reserves stock idempotently with optimistic lock retries,
     * evicts stale product cache entries on change, and publishes the reservation status back to Kafka.
     */
    @KafkaListener(topics = "order-placed", groupId = "inventory-group")
    public void consumeOrderPlacedEvent(OrderPlacedEvent event) {
        log.info("Received OrderPlacedEvent from Kafka for order ID: {}", event.getOrderId());

        ReservationResult result = reserveWithRetry(event);

        if (!result.duplicate() && InventoryReservationService.STATUS_RESERVED.equals(result.status())) {
            productService.evictProductCache();
        }

        if (event.getOrderId() != null) {
            inventoryProducer.sendInventoryStatus(InventoryReservedEvent.builder()
                    .orderId(event.getOrderId())
                    .userId(event.getUserId())
                    .amount(event.getAmount())
                    .status(result.status())
                    .build());
        }
    }

    private ReservationResult reserveWithRetry(OrderPlacedEvent event) {
        for (int attempt = 1; attempt <= MAX_LOCK_RETRIES; attempt++) {
            try {
                return reservationService.reserveStock(event);
            } catch (ObjectOptimisticLockingFailureException ex) {
                log.warn("Optimistic lock conflict for order ID: {} on attempt {}/{}. Retrying...",
                        event.getOrderId(), attempt, MAX_LOCK_RETRIES);
            } catch (DataIntegrityViolationException ex) {
                log.warn("Concurrent duplicate reservation insert detected for order ID: {}. Fetching saved status.",
                        event.getOrderId());
                String recordedStatus = reservationService.findRecordedStatus(event.getOrderId())
                        .orElse(InventoryReservationService.STATUS_FAILED);
                return new ReservationResult(recordedStatus, true);
            }
        }

        log.error("Exceeded {} optimistic lock retries for order ID: {}. Marking reservation as FAILED.",
                MAX_LOCK_RETRIES, event.getOrderId());
        return new ReservationResult(InventoryReservationService.STATUS_FAILED, false);
    }
}
