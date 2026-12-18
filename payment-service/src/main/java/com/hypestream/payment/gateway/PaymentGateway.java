package com.hypestream.payment.gateway;

import java.math.BigDecimal;

/**
 * Strategy interface abstracting payment provider integrations (Stripe SDK vs local mock fallback).
 */
public interface PaymentGateway {

    /**
     * Normalized outcome of a payment provider charge attempt.
     */
    record PaymentChargeResult(boolean success, String transactionId, String gatewayProvider, String failureReason) {}

    /**
     * Charges the given amount for an order idempotently using orderId as the correlation key.
     */
    PaymentChargeResult charge(Long orderId, BigDecimal amount);
}
