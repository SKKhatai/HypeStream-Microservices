package com.hypestream.auth.service;

import com.hypestream.auth.model.User;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

/**
 * Generates an RSA key pair for signing RS256 JWT tokens and exposes the public key as a JWKS payload.
 */
@Service
public class JwtKeyService {

    private final RSAKey rsaKey;
    private final String issuer;

    @Getter
    private final long expirationSeconds;

    public JwtKeyService(
            @Value("${auth.jwt.issuer:http://localhost:8084}") String issuer,
            @Value("${auth.jwt.expiration-seconds:86400}") long expirationSeconds) {
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
        this.rsaKey = generateRsaKey();
    }

    /**
     * Issues an RS256-signed JWT containing user identity claims (sub, email, name, scope).
     */
    public String generateToken(User user) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(user.getId().toString())
                .issuer(issuer)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(expirationSeconds)))
                .claim("email", user.getEmail())
                .claim("name", user.getName())
                .claim("scope", user.getRole())
                .build();

        SignedJWT signedJwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaKey.getKeyID()).build(),
                claims
        );

        try {
            signedJwt.sign(new RSASSASigner(rsaKey));
            return signedJwt.serialize();
        } catch (JOSEException ex) {
            throw new IllegalStateException("Failed to sign JWT token", ex);
        }
    }

    /**
     * Returns the public JWK Set served at /.well-known/jwks.json for OAuth2 Resource Server verification.
     */
    public Map<String, Object> getPublicJwkSet() {
        return new JWKSet(rsaKey.toPublicJWK()).toJSONObject();
    }

    private RSAKey generateRsaKey() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair keyPair = generator.generateKeyPair();
            return new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                    .privateKey((RSAPrivateKey) keyPair.getPrivate())
                    .keyID("hypestream-" + UUID.randomUUID().toString().substring(0, 8))
                    .build();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("RSA algorithm unavailable", ex);
        }
    }
}
