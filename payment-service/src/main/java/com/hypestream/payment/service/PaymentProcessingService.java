package com.hypestream.payment.service;

import com.hypestream.payment.event.InventoryReservedEvent;
import com.hypestream.payment.gateway.PaymentGateway;
import com.hypestream.payment.gateway.PaymentGateway.PaymentChargeResult;
import com.hypestream.payment.model.Payment;
import com.hypestream.payment.model.PaymentStatus;
import com.hypestream.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentProcessingService {

    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;

    /**
     * Processes payment idempotently for a reserved order and persists the result in MySQL.
     */
    public Payment processPayment(InventoryReservedEvent event) {
        Long orderId = event.getOrderId();
        Optional<Payment> existing = paymentRepository.findByOrderId(orderId);
        if (existing.isPresent()) {
            log.info("Duplicate payment request for order ID {}. Returning existing payment status: {}",
                    orderId, existing.get().getStatus());
            return existing.get();
        }

        BigDecimal amount = event.getAmount();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            log.warn("Invalid payment amount '{}' for order ID {}. Recording FAILED payment.", amount, orderId);
            return saveIdempotently(Payment.builder()
                    .orderId(orderId)
                    .userId(event.getUserId())
                    .transactionId("invalid_" + UUID.randomUUID().toString().substring(0, 8))
                    .amount(amount != null ? amount : BigDecimal.ZERO)
                    .status(PaymentStatus.FAILED)
                    .gatewayProvider("VALIDATION")
                    .build());
        }

        PaymentChargeResult chargeResult = paymentGateway.charge(orderId, amount);
        Payment payment = Payment.builder()
                .orderId(orderId)
                .userId(event.getUserId())
                .transactionId(chargeResult.transactionId())
                .amount(amount)
                .status(chargeResult.success() ? PaymentStatus.SUCCESS : PaymentStatus.FAILED)
                .gatewayProvider(chargeResult.gatewayProvider())
                .build();

        return saveIdempotently(payment);
    }

    private Payment saveIdempotently(Payment payment) {
        try {
            return paymentRepository.save(payment);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Concurrent payment insert detected for order ID {}. Returning persisted record.",
                    payment.getOrderId());
            return paymentRepository.findByOrderId(payment.getOrderId())
                    .orElseThrow(() -> ex);
        }
    }
}
