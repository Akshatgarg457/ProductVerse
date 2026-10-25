package com.custommarket.backend.service;

import com.custommarket.backend.dto.AuthResponse;
import com.custommarket.backend.dto.LoginRequest;
import com.custommarket.backend.dto.RegisterRequest;
import com.custommarket.backend.model.Role;
import com.custommarket.backend.model.User;
import com.custommarket.backend.repository.UserRepository;
import com.custommarket.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already registered");
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.USER);

        User savedUser = userRepository.save(user);
        return new AuthResponse(
                null,
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
    }

    public AuthResponse login(LoginRequest request) {
        Optional<User> user = request.getEmailOrUsername().contains("@")
                ? userRepository.findByEmail(request.getEmailOrUsername())
                : userRepository.findByUsername(request.getEmailOrUsername());

        User authenticatedUser = user.orElseThrow(this::invalidCredentials);
        if (!passwordEncoder.matches(request.getPassword(), authenticatedUser.getPassword())) {
            throw invalidCredentials();
        }

        return new AuthResponse(
                jwtService.generateToken(authenticatedUser),
                authenticatedUser.getId(),
                authenticatedUser.getName(),
                authenticatedUser.getUsername(),
                authenticatedUser.getEmail(),
                authenticatedUser.getRole()
        );
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }
}

