package com.hypestream.payment.controller;

import com.hypestream.payment.model.Payment;
import com.hypestream.payment.model.PaymentStatus;
import com.hypestream.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private PaymentController controller;

    @Test
    void getAllPayments_filtersByUserIdWhenHeaderPresent() {
        List<Payment> userPayments = List.of(Payment.builder().id(1L).orderId(55L).userId(7L).build());
        when(paymentRepository.findByUserId(7L)).thenReturn(userPayments);

        List<Payment> result = controller.getAllPayments(7L, "USER");

        assertEquals(1, result.size());
        verify(paymentRepository).findByUserId(7L);
        verify(paymentRepository, never()).findAll();
    }

    @Test
    void getAllPayments_throwsUnauthorizedWhenHeadersMissing() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getAllPayments(null, "USER"));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(paymentRepository);
    }

    @Test
    void getAllPayments_allowsAdminWithoutUserId() {
        List<Payment> allPayments = List.of(Payment.builder().id(1L).orderId(55L).userId(7L).build());
        when(paymentRepository.findAll()).thenReturn(allPayments);

        List<Payment> result = controller.getAllPayments(null, "ADMIN");

        assertEquals(1, result.size());
        verify(paymentRepository).findAll();
    }

    @Test
    void getPaymentByOrderId_returnsPaymentForOwner() {
        Payment payment = Payment.builder()
                .id(1L)
                .orderId(55L)
                .userId(7L)
                .status(PaymentStatus.SUCCESS)
                .build();
        when(paymentRepository.findByOrderId(55L)).thenReturn(Optional.of(payment));

        ResponseEntity<Payment> response = controller.getPaymentByOrderId(55L, 7L, "USER");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(55L, response.getBody().getOrderId());
    }

    @Test
    void getPaymentByOrderId_throwsForbiddenForDifferentUser() {
        Payment payment = Payment.builder()
                .id(1L)
                .orderId(55L)
                .userId(7L)
                .status(PaymentStatus.SUCCESS)
                .build();
        when(paymentRepository.findByOrderId(55L)).thenReturn(Optional.of(payment));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getPaymentByOrderId(55L, 99L, "USER"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void getPaymentByOrderId_allowsAdminForDifferentUser() {
        Payment payment = Payment.builder()
                .id(1L)
                .orderId(55L)
                .userId(7L)
                .status(PaymentStatus.SUCCESS)
                .build();
        when(paymentRepository.findByOrderId(55L)).thenReturn(Optional.of(payment));

        ResponseEntity<Payment> response = controller.getPaymentByOrderId(55L, 1L, "ADMIN");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(55L, response.getBody().getOrderId());
    }

    @Test
    void getPaymentByOrderId_throwsUnauthorizedWhenHeadersMissing() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> controller.getPaymentByOrderId(55L, null, null));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
        verifyNoInteractions(paymentRepository);
    }
}
