package com.hypestream.payment.consumer;

import com.hypestream.payment.event.InventoryReservedEvent;
import com.hypestream.payment.event.PaymentStatusEvent;
import com.hypestream.payment.model.Payment;
import com.hypestream.payment.producer.PaymentProducer;
import com.hypestream.payment.service.PaymentProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryEventConsumer {

    private final PaymentProcessingService paymentProcessingService;
    private final PaymentProducer paymentProducer;

    /**
     * Listens to "order-stock-status" and initiates payment only when stock is RESERVED.
     */
    @KafkaListener(topics = "order-stock-status", groupId = "payment-group")
    public void consumeInventoryReservedEvent(InventoryReservedEvent event) {
        log.info("Received InventoryReservedEvent for order ID: {} with status: {}",
                event.getOrderId(), event.getStatus());

        if (!"RESERVED".equalsIgnoreCase(event.getStatus())) {
            log.info("Skipping payment for order ID {} because inventory status is '{}'",
                    event.getOrderId(), event.getStatus());
            return;
        }

        Payment payment = paymentProcessingService.processPayment(event);

        paymentProducer.sendPaymentStatus(PaymentStatusEvent.builder()
                .orderId(payment.getOrderId())
                .transactionId(payment.getTransactionId())
                .status(payment.getStatus().name())
                .build());
    }
}
