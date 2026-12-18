package com.hypestream.inventory.consumer;

import com.hypestream.inventory.event.PaymentStatusEvent;
import com.hypestream.inventory.service.InventoryReservationService;
import com.hypestream.inventory.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentStatusConsumer {

    private static final int MAX_LOCK_RETRIES = 3;

    private final InventoryReservationService reservationService;
    private final ProductService productService;

    /**
     * Listens to "payment-status" and executes a compensating stock release if payment failed.
     */
    @KafkaListener(
            topics = "payment-status",
            groupId = "inventory-payment-group",
            properties = "spring.json.value.default.type=com.hypestream.inventory.event.PaymentStatusEvent"
    )
    public void consumePaymentStatusEvent(PaymentStatusEvent event) {
        log.info("Received PaymentStatusEvent for order ID: {} with status: {}",
                event.getOrderId(), event.getStatus());

        if (!"FAILED".equalsIgnoreCase(event.getStatus())) {
            return;
        }

        if (releaseWithRetry(event.getOrderId())) {
            productService.evictProductCache();
        }
    }

    private boolean releaseWithRetry(Long orderId) {
        for (int attempt = 1; attempt <= MAX_LOCK_RETRIES; attempt++) {
            try {
                return reservationService.releaseStock(orderId);
            } catch (ObjectOptimisticLockingFailureException ex) {
                log.warn("Optimistic lock conflict while releasing stock for order ID: {} (attempt {}/{}).",
                        orderId, attempt, MAX_LOCK_RETRIES);
            }
        }

        log.error("Exceeded {} optimistic lock retries releasing stock for order ID: {}.",
                MAX_LOCK_RETRIES, orderId);
        return false;
    }
}
