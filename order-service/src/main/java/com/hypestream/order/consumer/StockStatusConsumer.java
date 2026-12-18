package com.hypestream.order.consumer;

import com.hypestream.order.event.InventoryReservedEvent;
import com.hypestream.order.model.Order;
import com.hypestream.order.model.OrderStatus;
import com.hypestream.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockStatusConsumer {

    private final OrderRepository orderRepository;

    /**
     * Kafka Listener that consumes events from the "order-stock-status" topic.
     * Cancels the order immediately if stock reservation fails; otherwise keeps it PENDING
     * while payment-service processes the charge.
     */
    @KafkaListener(topics = "order-stock-status", groupId = "order-group")
    public void consumeStockStatusEvent(InventoryReservedEvent event) {
        log.info("Received InventoryReservedEvent from Kafka for order ID: {} with status: {}", 
                event.getOrderId(), event.getStatus());

        if ("RESERVED".equalsIgnoreCase(event.getStatus())) {
            log.info("Stock reserved for order ID {}. Waiting for payment-service result.", event.getOrderId());
            return;
        }

        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus(OrderStatus.CANCELLED);
            orderRepository.save(order);
            log.info("Order ID {} status updated to CANCELLED due to inventory failure", order.getId());
        });
    }
}
