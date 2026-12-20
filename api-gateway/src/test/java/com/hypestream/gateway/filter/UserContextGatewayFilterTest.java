package com.hypestream.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class UserContextGatewayFilterTest {

    private final UserContextGatewayFilter filter = new UserContextGatewayFilter();

    @Test
    void filter_stripsSpoofedHeadersWhenUnauthenticated() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/products")
                .header("X-User-Id", "999")
                .header("X-User-Email", "hacker@evil.com")
                .header("X-User-Role", "ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertNull(forwarded.get().getRequest().getHeaders().getFirst("X-User-Id"));
        assertNull(forwarded.get().getRequest().getHeaders().getFirst("X-User-Email"));
        assertNull(forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }

    @Test
    void filter_forwardsVerifiedJwtUserClaimsDownstream() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/orders")
                .header("X-User-Id", "999")
                .header("X-User-Role", "ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject("7")
                .claim("email", "rahul@example.com")
                .claim("scope", "USER")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        JwtAuthenticationToken auth = new JwtAuthenticationToken(jwt);

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain)
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth))
                .block();

        assertEquals("7", forwarded.get().getRequest().getHeaders().getFirst("X-User-Id"));
        assertEquals("rahul@example.com", forwarded.get().getRequest().getHeaders().getFirst("X-User-Email"));
        assertEquals("USER", forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }
}
