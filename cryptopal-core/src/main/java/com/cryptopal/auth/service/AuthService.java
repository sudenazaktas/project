package com.cryptopal.auth.service;

import com.cryptopal.auth.dto.AuthResponse;
import com.cryptopal.auth.dto.LoginRequest;
import com.cryptopal.auth.dto.RegisterRequest;
import com.cryptopal.auth.model.User;
import com.cryptopal.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final SessionService sessionService;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        BigDecimal randomBalance = BigDecimal.valueOf(
                ThreadLocalRandom.current().nextDouble(10000, 100000)
        ).setScale(2, RoundingMode.HALF_UP);

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .balance(randomBalance)
                .createdAt(LocalDateTime.now())
                .build();

        user = userRepository.save(user);
        log.info("User registered: {} with balance: ${}", user.getUsername(), user.getBalance());

        String token = sessionService.createSession(user.getId(), user.getUsername());

        return AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .balance(user.getBalance())
                .message("Registration successful. Welcome to CryptoPal!")
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new RuntimeException("Invalid password");
        }

        String token = sessionService.createSession(user.getId(), user.getUsername());
        log.info("User logged in: {}", user.getUsername());

        return AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .balance(user.getBalance())
                .message("Login successful")
                .build();
    }

    public void logout(String token) {
        sessionService.removeSession(token);
    }
}
