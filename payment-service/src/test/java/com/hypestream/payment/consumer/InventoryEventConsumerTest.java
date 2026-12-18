package com.hypestream.payment.consumer;

import com.hypestream.payment.event.InventoryReservedEvent;
import com.hypestream.payment.event.PaymentStatusEvent;
import com.hypestream.payment.model.Payment;
import com.hypestream.payment.model.PaymentStatus;
import com.hypestream.payment.producer.PaymentProducer;
import com.hypestream.payment.service.PaymentProcessingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryEventConsumerTest {

    @Mock
    private PaymentProcessingService processingService;

    @Mock
    private PaymentProducer paymentProducer;

    @InjectMocks
    private InventoryEventConsumer consumer;

    @Test
    void consumeInventoryReservedEvent_processesPaymentAndPublishesStatusWhenReserved() {
        InventoryReservedEvent event = InventoryReservedEvent.builder()
                .orderId(20L)
                .amount(new BigDecimal("300.00"))
                .status("RESERVED")
                .build();
        Payment payment = Payment.builder()
                .orderId(20L)
                .transactionId("pi_ok_20")
                .status(PaymentStatus.SUCCESS)
                .build();

        when(processingService.processPayment(event)).thenReturn(payment);

        consumer.consumeInventoryReservedEvent(event);

        verify(paymentProducer).sendPaymentStatus(PaymentStatusEvent.builder()
                .orderId(20L)
                .transactionId("pi_ok_20")
                .status("SUCCESS")
                .build());
    }

    @Test
    void consumeInventoryReservedEvent_skipsPaymentWhenInventoryFailed() {
        InventoryReservedEvent event = InventoryReservedEvent.builder()
                .orderId(21L)
                .amount(new BigDecimal("300.00"))
                .status("FAILED")
                .build();

        consumer.consumeInventoryReservedEvent(event);

        verifyNoInteractions(processingService, paymentProducer);
    }
}
