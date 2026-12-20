package com.hypestream.auth.controller;

import com.hypestream.auth.service.JwtKeyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Exposes the OAuth2-standard JWKS public key endpoint used by api-gateway to verify JWT signatures.
 */
@RestController
@RequiredArgsConstructor
public class JwksController {

    private final JwtKeyService jwtKeyService;

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> getJwks() {
        return jwtKeyService.getPublicJwkSet();
    }
}
