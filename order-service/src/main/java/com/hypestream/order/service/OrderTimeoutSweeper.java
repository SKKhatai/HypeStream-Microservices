package com.hypestream.order.service;

import com.hypestream.order.model.Order;
import com.hypestream.order.model.OrderStatus;
import com.hypestream.order.repository.OrderRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Periodically sweeps stale PENDING orders past the SAGA timeout window and marks them CANCELLED.
 */
@Service
@Slf4j
public class OrderTimeoutSweeper {

    private final OrderRepository orderRepository;
    private final long timeoutMinutes;

    public OrderTimeoutSweeper(
            OrderRepository orderRepository,
            @Value("${order.saga.timeout-minutes:5}") long timeoutMinutes) {
        this.orderRepository = orderRepository;
        this.timeoutMinutes = timeoutMinutes;
    }

    @Scheduled(fixedDelayString = "${order.saga.sweep-interval-ms:60000}")
    @Transactional
    public int cancelStalePendingOrders() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(timeoutMinutes);
        List<Order> staleOrders = orderRepository.findByStatusAndCreatedAtBefore(OrderStatus.PENDING, cutoff);
        if (staleOrders.isEmpty()) {
            return 0;
        }

        staleOrders.forEach(order -> {
            order.setStatus(OrderStatus.CANCELLED);
            log.warn("SAGA timeout reached ({} min) for order ID {}. Marking as CANCELLED.",
                    timeoutMinutes, order.getId());
        });
        orderRepository.saveAll(staleOrders);
        return staleOrders.size();
    }
}
