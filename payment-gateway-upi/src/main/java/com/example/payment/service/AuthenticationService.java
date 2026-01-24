package com.example.payment.service;

import com.example.payment.config.JwtService;
import com.example.payment.dto.AuthRequest;
import com.example.payment.dto.AuthResponse;
import com.example.payment.dto.RegisterRequest;
import com.example.payment.model.User;
import com.example.payment.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthenticationService(UserRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService, AuthenticationManager authenticationManager) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    public AuthResponse register(RegisterRequest request) {
        var user = new User();
        user.setFullName(request.getFullName());
        user.setUsername(request.getUsername()); // phone number
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setUpiId(request.getUsername() + "@upi"); // auto-generate UPI ID
        
        repository.save(user);
        var jwtToken = jwtService.generateToken(user);
        return new AuthResponse(jwtToken, user.getUpiId(), user.getUsername());
    }

    public AuthResponse authenticate(AuthRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );
        var user = repository.findByUsername(request.getUsername())
                .orElseThrow();
        var jwtToken = jwtService.generateToken(user);
        return new AuthResponse(jwtToken, user.getUpiId(), user.getUsername());
    }
}
