package com.hypestream.auth.service;

import com.hypestream.auth.dto.AuthDtos.AuthResponse;
import com.hypestream.auth.dto.AuthDtos.LoginRequest;
import com.hypestream.auth.dto.AuthDtos.RegisterRequest;
import com.hypestream.auth.model.User;
import com.hypestream.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtKeyService jwtKeyService = new JwtKeyService("http://localhost:8084", 3600L);

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtKeyService);
    }

    @Test
    void register_hashesPasswordAndReturnsJwtToken() {
        RegisterRequest request = new RegisterRequest("Rahul", "Rahul@Example.com", "secret123");
        when(userRepository.existsByEmail("rahul@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        AuthResponse response = authService.register(request);

        assertEquals(1L, response.getUserId());
        assertEquals("rahul@example.com", response.getEmail());
        assertEquals("Bearer", response.getTokenType());
        assertNotNull(response.getAccessToken());
    }

    @Test
    void register_throwsConflictWhenEmailExists() {
        when(userRepository.existsByEmail("rahul@example.com")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(new RegisterRequest("Rahul", "rahul@example.com", "secret123")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_returnsTokenOnValidCredentials() {
        User saved = User.builder()
                .id(2L)
                .name("Priya")
                .email("priya@example.com")
                .password(passwordEncoder.encode("mypassword"))
                .role("USER")
                .build();
        when(userRepository.findByEmail("priya@example.com")).thenReturn(Optional.of(saved));

        AuthResponse response = authService.login(new LoginRequest("priya@example.com", "mypassword"));

        assertEquals(2L, response.getUserId());
        assertNotNull(response.getAccessToken());
    }

    @Test
    void login_throwsUnauthorizedOnWrongPassword() {
        User saved = User.builder()
                .id(2L)
                .email("priya@example.com")
                .password(passwordEncoder.encode("mypassword"))
                .build();
        when(userRepository.findByEmail("priya@example.com")).thenReturn(Optional.of(saved));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequest("priya@example.com", "wrongpass")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }
}
