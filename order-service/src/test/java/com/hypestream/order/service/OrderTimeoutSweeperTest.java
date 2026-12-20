package com.hypestream.order.service;

import com.hypestream.order.model.Order;
import com.hypestream.order.model.OrderStatus;
import com.hypestream.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderTimeoutSweeperTest {

    @Mock
    private OrderRepository orderRepository;

    @Test
    void cancelStalePendingOrders_cancelsExpiredOrders() {
        Order stale = Order.builder().id(10L).status(OrderStatus.PENDING).build();
        when(orderRepository.findByStatusAndCreatedAtBefore(eq(OrderStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of(stale));

        OrderTimeoutSweeper sweeper = new OrderTimeoutSweeper(orderRepository, 5L);
        int cancelledCount = sweeper.cancelStalePendingOrders();

        assertEquals(1, cancelledCount);
        assertEquals(OrderStatus.CANCELLED, stale.getStatus());
        verify(orderRepository).saveAll(List.of(stale));
    }
}
