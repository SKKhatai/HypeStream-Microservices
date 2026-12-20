package com.hypestream.auth.service;

import com.hypestream.auth.dto.AuthDtos.AuthResponse;
import com.hypestream.auth.dto.AuthDtos.LoginRequest;
import com.hypestream.auth.dto.AuthDtos.RegisterRequest;
import com.hypestream.auth.model.User;
import com.hypestream.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtKeyService jwtKeyService;

    /**
     * Registers a new customer with a BCrypt-hashed password and issues an initial JWT access token.
     */
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .role("USER")
                .build();

        User saved = userRepository.save(user);
        log.info("Registered new user ID: {} ({})", saved.getId(), saved.getEmail());
        return buildAuthResponse(saved);
    }

    /**
     * Authenticates an existing customer via BCrypt verification and issues a signed JWT access token.
     */
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        log.info("User logged in successfully: {} (ID: {})", user.getEmail(), user.getId());
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        return AuthResponse.builder()
                .accessToken(jwtKeyService.generateToken(user))
                .tokenType("Bearer")
                .expiresIn(jwtKeyService.getExpirationSeconds())
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }
}
