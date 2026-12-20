package com.hypestream.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

/**
 * Provides graceful HTTP 503 fallback JSON responses when Resilience4j circuit breakers trip.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    /**
     * Fallback handler for order-service routes (handles both GET and POST forwarded requests).
     */
    @RequestMapping("/orders")
    public Mono<ResponseEntity<Map<String, Object>>> orderFallback() {
        return buildFallback("order-service",
                "Order service is currently experiencing high drop traffic or maintenance. Please try again shortly.");
    }

    /**
     * Fallback handler for inventory-service routes when product catalog or inventory is unavailable.
     */
    @RequestMapping("/inventory")
    public Mono<ResponseEntity<Map<String, Object>>> inventoryFallback() {
        return buildFallback("inventory-service",
                "Inventory service is temporarily unavailable. Please refresh in a few seconds.");
    }

    /**
     * Fallback handler for payment-service routes when payment lookup is unavailable.
     */
    @RequestMapping("/payments")
    public Mono<ResponseEntity<Map<String, Object>>> paymentFallback() {
        return buildFallback("payment-service",
                "Payment service is temporarily unavailable. Please check your payment status shortly.");
    }

    private Mono<ResponseEntity<Map<String, Object>>> buildFallback(String service, String message) {
        Map<String, Object> body = Map.of(
                "service", service,
                "status", "FALLBACK",
                "message", message,
                "timestamp", Instant.now().toString()
        );
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body));
    }
}
