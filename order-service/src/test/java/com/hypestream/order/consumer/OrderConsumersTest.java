package com.hypestream.order.consumer;

import com.hypestream.order.event.InventoryReservedEvent;
import com.hypestream.order.event.PaymentStatusEvent;
import com.hypestream.order.model.Order;
import com.hypestream.order.model.OrderStatus;
import com.hypestream.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderConsumersTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private StockStatusConsumer stockStatusConsumer;

    @InjectMocks
    private PaymentStatusConsumer paymentStatusConsumer;

    @Test
    void stockStatusConsumer_keepsOrderPendingWhenReserved() {
        InventoryReservedEvent event = InventoryReservedEvent.builder()
                .orderId(401L)
                .amount(new BigDecimal("300.00"))
                .status("RESERVED")
                .build();

        stockStatusConsumer.consumeStockStatusEvent(event);

        verifyNoInteractions(orderRepository);
    }

    @Test
    void stockStatusConsumer_cancelsOrderWhenInventoryFailed() {
        Order order = Order.builder().id(402L).status(OrderStatus.PENDING).build();
        when(orderRepository.findById(402L)).thenReturn(Optional.of(order));

        stockStatusConsumer.consumeStockStatusEvent(InventoryReservedEvent.builder()
                .orderId(402L)
                .status("FAILED")
                .build());

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void paymentStatusConsumer_confirmsOrderWhenPaymentSuccess() {
        Order order = Order.builder().id(403L).status(OrderStatus.PENDING).build();
        when(orderRepository.findById(403L)).thenReturn(Optional.of(order));

        paymentStatusConsumer.consumePaymentStatusEvent(PaymentStatusEvent.builder()
                .orderId(403L)
                .transactionId("pi_ok")
                .status("SUCCESS")
                .build());

        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void paymentStatusConsumer_cancelsOrderWhenPaymentFailed() {
        Order order = Order.builder().id(404L).status(OrderStatus.PENDING).build();
        when(orderRepository.findById(404L)).thenReturn(Optional.of(order));

        paymentStatusConsumer.consumePaymentStatusEvent(PaymentStatusEvent.builder()
                .orderId(404L)
                .transactionId("pi_fail")
                .status("FAILED")
                .build());

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(orderRepository).save(order);
    }
}
