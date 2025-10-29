package com.comp5348.store.service;

import com.comp5348.store.dto.LoginRequest;
import com.comp5348.store.dto.LoginResponse;
import com.comp5348.store.model.User;
import com.comp5348.store.repository.UserRepository;
import com.comp5348.store.config.SecurityConfig.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.Optional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<LoginResponse> login(LoginRequest request) {
        System.out.println("=== Login Attempt ===");
        System.out.println("Username: " + request.username());
        
        Optional<User> userOpt = userRepository.findByUsername(request.username());
        
        if (userOpt.isEmpty()) {
            System.out.println("User not found: " + request.username());
            return Optional.empty();
        }

        User user = userOpt.get();
        System.out.println("User found - ID: " + user.getId() + ", Role: " + user.getRole());
        
        // Verify password
        String inputHash = passwordEncoder.encode(request.password());
        String storedHash = user.getPasswordHash();
        System.out.println("Password match: " + inputHash.equals(storedHash));
        
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            System.out.println("Password mismatch for user: " + request.username());
            return Optional.empty();
        }

        // Generate simple token (in production, use JWT)
        String token = Base64.getEncoder().encodeToString(
            (user.getId() + ":" + user.getUsername() + ":" + user.getRole()).getBytes()
        );

        System.out.println("Login successful - User ID: " + user.getId());
        return Optional.of(new LoginResponse(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getRole(),
            token
        ));
    }

    public User createUser(String username, String password, String email, String role) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setEmail(email);
        user.setRole(role);
        return userRepository.save(user);
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<LoginResponse> register(String username, String password, String email) {
        // Check if username already exists
        if (userRepository.findByUsername(username).isPresent()) {
            return Optional.empty();
        }

        // Create new customer user
        User user = createUser(username, password, email, "CUSTOMER");

        // Generate token
        String token = Base64.getEncoder().encodeToString(
            (user.getId() + ":" + user.getUsername() + ":" + user.getRole()).getBytes()
        );

        return Optional.of(new LoginResponse(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getRole(),
            token
        ));
    }
}

