package com.hypestream.auth.seeder;

import com.hypestream.auth.model.User;
import com.hypestream.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminSeederTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void run_createsDefaultAdminWhenNotPresent() {
        when(userRepository.existsByEmail("admin@hypestream.com")).thenReturn(false);

        AdminSeeder seeder = new AdminSeeder(
                userRepository, passwordEncoder, "HypeStream Admin", "Admin@HypeStream.com", "admin123");
        seeder.run();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("admin@hypestream.com", captor.getValue().getEmail());
        assertEquals("ADMIN", captor.getValue().getRole());
        assertTrue(passwordEncoder.matches("admin123", captor.getValue().getPassword()));
    }

    @Test
    void run_skipsCreationWhenAdminAlreadyExists() {
        when(userRepository.existsByEmail("admin@hypestream.com")).thenReturn(true);

        AdminSeeder seeder = new AdminSeeder(
                userRepository, passwordEncoder, "HypeStream Admin", "admin@hypestream.com", "admin123");
        seeder.run();

        verify(userRepository, never()).save(any());
    }
}
