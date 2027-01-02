package com.hypestream.payment.service;

import com.hypestream.payment.event.InventoryReservedEvent;
import com.hypestream.payment.gateway.PaymentGateway;
import com.hypestream.payment.gateway.PaymentGateway.PaymentChargeResult;
import com.hypestream.payment.model.Payment;
import com.hypestream.payment.model.PaymentStatus;
import com.hypestream.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentProcessingServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentGateway paymentGateway;

    @InjectMocks
    private PaymentProcessingService processingService;

    @Test
    void processPayment_chargesGatewayAndSavesSuccess() {
        InventoryReservedEvent event = InventoryReservedEvent.builder()
                .orderId(10L)
                .userId(7L)
                .amount(new BigDecimal("300.00"))
                .status("RESERVED")
                .build();

        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.empty());
        when(paymentGateway.charge(10L, new BigDecimal("300.00")))
                .thenReturn(new PaymentChargeResult(true, "pi_test_123", "STRIPE", null));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment result = processingService.processPayment(event);

        assertEquals(7L, result.getUserId());
        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
        assertEquals("pi_test_123", result.getTransactionId());
        assertEquals("STRIPE", result.getGatewayProvider());
    }

    @Test
    void processPayment_savesFailedWhenGatewayDeclines() {
        InventoryReservedEvent event = InventoryReservedEvent.builder()
                .orderId(11L)
                .amount(new BigDecimal("1500.00"))
                .status("RESERVED")
                .build();

        when(paymentRepository.findByOrderId(11L)).thenReturn(Optional.empty());
        when(paymentGateway.charge(11L, new BigDecimal("1500.00")))
                .thenReturn(new PaymentChargeResult(false, "pi_fail_456", "STRIPE", "card_declined"));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment result = processingService.processPayment(event);

        assertEquals(PaymentStatus.FAILED, result.getStatus());
        assertEquals("pi_fail_456", result.getTransactionId());
    }

    @Test
    void processPayment_skipsGatewayForDuplicateOrderId() {
        Payment existing = Payment.builder()
                .id(1L)
                .orderId(10L)
                .transactionId("pi_existing")
                .amount(new BigDecimal("300.00"))
                .status(PaymentStatus.SUCCESS)
                .gatewayProvider("STRIPE")
                .build();
        InventoryReservedEvent event = InventoryReservedEvent.builder()
                .orderId(10L)
                .amount(new BigDecimal("300.00"))
                .status("RESERVED")
                .build();

        when(paymentRepository.findByOrderId(10L)).thenReturn(Optional.of(existing));

        Payment result = processingService.processPayment(event);

        assertEquals("pi_existing", result.getTransactionId());
        verifyNoInteractions(paymentGateway);
        verify(paymentRepository, never()).save(any());
    }
}
