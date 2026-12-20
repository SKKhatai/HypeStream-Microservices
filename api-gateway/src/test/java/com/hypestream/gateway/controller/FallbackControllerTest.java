package com.hypestream.gateway.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FallbackControllerTest {

    private final FallbackController controller = new FallbackController();

    @Test
    void orderFallback_returnsServiceUnavailableWithFallbackPayload() {
        ResponseEntity<Map<String, Object>> response = controller.orderFallback().block();

        assertNotNull(response);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("order-service", response.getBody().get("service"));
        assertEquals("FALLBACK", response.getBody().get("status"));
        assertNotNull(response.getBody().get("timestamp"));
    }

    @Test
    void inventoryFallback_returnsServiceUnavailableWithFallbackPayload() {
        ResponseEntity<Map<String, Object>> response = controller.inventoryFallback().block();

        assertNotNull(response);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("inventory-service", response.getBody().get("service"));
        assertEquals("FALLBACK", response.getBody().get("status"));
    }

    @Test
    void paymentFallback_returnsServiceUnavailableWithFallbackPayload() {
        ResponseEntity<Map<String, Object>> response = controller.paymentFallback().block();

        assertNotNull(response);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("payment-service", response.getBody().get("service"));
        assertEquals("FALLBACK", response.getBody().get("status"));
    }
}
