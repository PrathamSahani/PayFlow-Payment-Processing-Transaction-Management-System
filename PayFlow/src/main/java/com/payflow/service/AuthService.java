package com.payflow.service;

import com.payflow.dto.AuthResponse;
import com.payflow.dto.LoginRequest;
import com.payflow.dto.RegisterRequest;
import com.payflow.entity.User;
import com.payflow.entity.Wallet;
import com.payflow.repository.UserRepository;
import com.payflow.repository.WalletRepository;
import com.payflow.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user: {}", request.getUsername());
        
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }
        
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
        user.setRole(User.UserRole.USER);
        user.setEnabled(true);
        
        user = userRepository.save(user);
        
        Wallet wallet = new Wallet();
        wallet.setWalletNumber("WAL" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        wallet.setBalance(java.math.BigDecimal.valueOf(10000.00));
        wallet.setCurrency("INR");
        wallet.setActive(true);
        wallet.setUser(user);
        
        walletRepository.save(wallet);
        
        String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name());
        
        log.info("User registered successfully: {}", user.getUsername());
        
        return new AuthResponse(token, "Bearer", user.getId(), user.getUsername(), user.getRole().name());
    }
    
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for user: {}", request.getUsername());
        
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name());
        
        log.info("User logged in successfully: {}", user.getUsername());
        
        return new AuthResponse(token, "Bearer", user.getId(), user.getUsername(), user.getRole().name());
    }
}
