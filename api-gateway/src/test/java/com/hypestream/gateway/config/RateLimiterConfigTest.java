package com.hypestream.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimiterConfigTest {

    private final KeyResolver keyResolver = new RateLimiterConfig().ipKeyResolver();

    @Test
    void ipKeyResolver_usesAuthenticatedPrincipalWhenLoggedIn() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/orders").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request)
                .mutate()
                .principal(reactor.core.publisher.Mono.just(new TestingAuthenticationToken("42", null)))
                .build();

        assertEquals("user:42", keyResolver.resolve(exchange).block());
    }

    @Test
    void ipKeyResolver_prefersFirstXForwardedForAddress() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/orders")
                .header("X-Forwarded-For", "203.0.113.5, 10.0.0.1")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        assertEquals("203.0.113.5", keyResolver.resolve(exchange).block());
    }

    @Test
    void ipKeyResolver_fallsBackToRemoteAddressWhenNoForwardedHeader() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/products")
                .remoteAddress(new InetSocketAddress("192.168.1.42", 54321))
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        assertEquals("192.168.1.42", keyResolver.resolve(exchange).block());
    }

    @Test
    void ipKeyResolver_returnsUnknownWhenNoAddressPresent() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/products").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        assertEquals("unknown", keyResolver.resolve(exchange).block());
    }
}
