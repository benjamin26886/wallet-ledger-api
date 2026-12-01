package com.nick.wallet.service;

import com.nick.wallet.dto.AuthResponse;
import com.nick.wallet.dto.LoginRequest;
import com.nick.wallet.dto.RegisterRequest;
import com.nick.wallet.exception.DuplicateResourceException;
import com.nick.wallet.exception.ResourceNotFoundException;
import com.nick.wallet.model.User;
import com.nick.wallet.model.Wallet;
import com.nick.wallet.repository.UserRepository;
import com.nick.wallet.repository.WalletRepository;
import com.nick.wallet.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            WalletRepository walletRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with email " + normalizedEmail + " already exists");
        }

        User user = new User(
                request.fullName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password())
        );
        User savedUser = userRepository.save(user);

        // Provision a default USD wallet atomically with the user so every account is ready to transact.
        Wallet wallet = walletRepository.save(new Wallet(savedUser, Wallet.DEFAULT_CURRENCY));

        String token = jwtService.generateToken(savedUser);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                wallet.getId()
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        // Delegates password verification to Spring Security's DaoAuthenticationProvider + BCrypt.
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + normalizedEmail));
        Wallet wallet = walletRepository.findByUserEmailAndCurrency(normalizedEmail, Wallet.DEFAULT_CURRENCY)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found for user: " + normalizedEmail));

        String token = jwtService.generateToken(user);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                wallet.getId()
        );
    }
}
