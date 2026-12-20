package com.hypestream.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Strips untrusted client identity headers and forwards verified JWT user claims downstream.
 */
@Component
public class UserContextGatewayFilter implements GlobalFilter, Ordered {

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_EMAIL_HEADER = "X-User-Email";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest sanitizedRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(USER_ID_HEADER);
                    headers.remove(USER_EMAIL_HEADER);
                    headers.remove(USER_ROLE_HEADER);
                })
                .build();

        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(auth -> auth != null && auth.getPrincipal() instanceof Jwt)
                .map(auth -> (Jwt) auth.getPrincipal())
                .map(jwt -> enrichExchange(exchange, sanitizedRequest, jwt))
                .defaultIfEmpty(exchange.mutate().request(sanitizedRequest).build())
                .flatMap(chain::filter);
    }

    private ServerWebExchange enrichExchange(ServerWebExchange exchange, ServerHttpRequest baseRequest, Jwt jwt) {
        ServerHttpRequest.Builder builder = baseRequest.mutate();
        if (jwt.getSubject() != null && !jwt.getSubject().isBlank()) {
            builder.header(USER_ID_HEADER, jwt.getSubject());
        }
        String email = jwt.getClaimAsString("email");
        if (email != null && !email.isBlank()) {
            builder.header(USER_EMAIL_HEADER, email);
        }
        String role = jwt.getClaimAsString("scope");
        if (role != null && !role.isBlank()) {
            builder.header(USER_ROLE_HEADER, role);
        }
        return exchange.mutate().request(builder.build()).build();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
