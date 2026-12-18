package com.hypestream.payment.gateway;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.PaymentIntentCreateParams.AutomaticPaymentMethods;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Stripe Java SDK payment gateway activated automatically when stripe.api-key is configured.
 */
@Component
@ConditionalOnExpression("!'${stripe.api-key:}'.trim().isEmpty()")
@Slf4j
public class StripePaymentGateway implements PaymentGateway {

    private static final String TEST_SUCCESS_METHOD = "pm_card_visa";
    private static final String TEST_DECLINE_METHOD = "pm_card_chargeDeclined";

    private final String apiKey;
    private final String currency;
    private final BigDecimal declineThreshold;

    public StripePaymentGateway(
            @Value("${stripe.api-key}") String apiKey,
            @Value("${stripe.currency:usd}") String currency,
            @Value("${stripe.decline-threshold:1000.00}") BigDecimal declineThreshold) {
        this.apiKey = apiKey;
        this.currency = currency;
        this.declineThreshold = declineThreshold;
    }

    @Override
    public PaymentChargeResult charge(Long orderId, BigDecimal amount) {
        long amountInCents = amount.multiply(BigDecimal.valueOf(100)).longValueExact();
        // Amounts above declineThreshold intentionally use Stripe's decline test card so SAGA rollback can be tested.
        String paymentMethod = amount.compareTo(declineThreshold) > 0
                ? TEST_DECLINE_METHOD
                : TEST_SUCCESS_METHOD;

        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(amountInCents)
                .setCurrency(currency)
                .setPaymentMethod(paymentMethod)
                .setConfirm(true)
                .setAutomaticPaymentMethods(AutomaticPaymentMethods.builder()
                        .setEnabled(true)
                        .setAllowRedirects(AutomaticPaymentMethods.AllowRedirects.NEVER)
                        .build())
                .putMetadata("orderId", orderId.toString())
                .build();

        RequestOptions options = RequestOptions.builder()
                .setApiKey(apiKey)
                .setIdempotencyKey("order-" + orderId)
                .build();

        try {
            PaymentIntent intent = PaymentIntent.create(params, options);
            boolean succeeded = "succeeded".equalsIgnoreCase(intent.getStatus());
            log.info("Stripe PaymentIntent {} for order ID {} finished with status '{}'",
                    intent.getId(), orderId, intent.getStatus());
            return new PaymentChargeResult(succeeded, intent.getId(), "STRIPE",
                    succeeded ? null : "Stripe status: " + intent.getStatus());
        } catch (StripeException ex) {
            String requestId = ex.getRequestId() != null
                    ? ex.getRequestId()
                    : "stripe_err_" + UUID.randomUUID().toString().substring(0, 8);
            log.warn("Stripe charge declined/failed for order ID {}: {}", orderId, ex.getMessage());
            return new PaymentChargeResult(false, requestId, "STRIPE", ex.getMessage());
        }
    }
}
