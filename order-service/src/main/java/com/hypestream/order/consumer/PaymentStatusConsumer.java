package com.hypestream.order.consumer;

import com.hypestream.order.event.PaymentStatusEvent;
import com.hypestream.order.model.OrderStatus;
import com.hypestream.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentStatusConsumer {

    private final OrderRepository orderRepository;

    /**
     * Consumes payment outcomes from "payment-status" and transitions the order to CONFIRMED or CANCELLED.
     */
    @KafkaListener(
            topics = "payment-status",
            groupId = "order-payment-group",
            properties = "spring.json.value.default.type=com.hypestream.order.event.PaymentStatusEvent"
    )
    public void consumePaymentStatusEvent(PaymentStatusEvent event) {
        log.info("Received PaymentStatusEvent for order ID: {} with status: {} (tx: {})",
                event.getOrderId(), event.getStatus(), event.getTransactionId());

        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            if ("SUCCESS".equalsIgnoreCase(event.getStatus())) {
                order.setStatus(OrderStatus.CONFIRMED);
            } else {
                order.setStatus(OrderStatus.CANCELLED);
            }
            orderRepository.save(order);
            log.info("Order ID {} status updated to {}", order.getId(), order.getStatus());
        });
    }
}
