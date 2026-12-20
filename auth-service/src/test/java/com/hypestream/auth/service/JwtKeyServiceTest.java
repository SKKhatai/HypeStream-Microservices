package com.hypestream.auth.service;

import com.hypestream.auth.model.User;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JwtKeyServiceTest {

    @Test
    void generateToken_producesValidRs256JwtVerifiableWithPublicJwks() throws Exception {
        JwtKeyService jwtKeyService = new JwtKeyService("http://localhost:8084", 3600L);
        User user = User.builder()
                .id(7L)
                .name("Rahul")
                .email("rahul@example.com")
                .role("USER")
                .build();

        String token = jwtKeyService.generateToken(user);
        Map<String, Object> jwkSetJson = jwtKeyService.getPublicJwkSet();

        SignedJWT parsed = SignedJWT.parse(token);
        RSAKey publicKey = (RSAKey) JWKSet.parse(jwkSetJson).getKeyByKeyId(parsed.getHeader().getKeyID());

        assertNotNull(publicKey);
        assertTrue(parsed.verify(new RSASSAVerifier(publicKey)));
        assertEquals("7", parsed.getJWTClaimsSet().getSubject());
        assertEquals("rahul@example.com", parsed.getJWTClaimsSet().getStringClaim("email"));
        assertEquals("USER", parsed.getJWTClaimsSet().getStringClaim("scope"));
    }
}
