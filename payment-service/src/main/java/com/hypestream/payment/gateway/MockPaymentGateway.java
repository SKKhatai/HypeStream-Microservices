package com.hypestream.payment.gateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Local fallback payment gateway used when no STRIPE_API_KEY is configured.
 */
@Component
@ConditionalOnExpression("'${stripe.api-key:}'.trim().isEmpty()")
@Slf4j
public class MockPaymentGateway implements PaymentGateway {

    private final BigDecimal declineThreshold;

    public MockPaymentGateway(@Value("${stripe.decline-threshold:1000.00}") BigDecimal declineThreshold) {
        this.declineThreshold = declineThreshold;
    }

    @Override
    public PaymentChargeResult charge(Long orderId, BigDecimal amount) {
        String txId = "mock_pi_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        if (amount.compareTo(declineThreshold) > 0) {
            log.warn("MockPaymentGateway declined order ID {} (amount {} > threshold {})",
                    orderId, amount, declineThreshold);
            return new PaymentChargeResult(false, txId, "MOCK", "Amount exceeds configured threshold");
        }

        log.info("MockPaymentGateway approved order ID {} for amount {} (tx: {})", orderId, amount, txId);
        return new PaymentChargeResult(true, txId, "MOCK", null);
    }
}
