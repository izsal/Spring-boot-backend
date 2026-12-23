package com.example.transactionmanagement.service;

import com.example.transactionmanagement.dto.LoginRequest;
import com.example.transactionmanagement.dto.LoginResponse;
import com.example.transactionmanagement.dto.UserResponse;
import com.example.transactionmanagement.repository.UserRepository;
import com.example.transactionmanagement.security.AccountDetails;
import com.example.transactionmanagement.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);
    private final SecureRandom random = new SecureRandom();
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        var credentials = UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password());
        var authentication = authenticationManager.authenticate(credentials);
        var user = ((AccountDetails) authentication.getPrincipal()).account();

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var expiresAt = Instant.now().plus(TOKEN_LIFETIME);
        user.issueToken(hash(token), expiresAt);
        return new LoginResponse("Bearer", token, expiresAt, UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public Optional<CurrentUser> authenticate(String token) {
        return userRepository.findByTokenHashAndTokenExpiresAtAfter(hash(token), Instant.now())
                .map(user -> new CurrentUser(user.getId(), user.isAdmin()));
    }

    @Transactional
    public void logout(String token) {
        userRepository.findByTokenHashAndTokenExpiresAtAfter(hash(token), Instant.now())
                .ifPresent(user -> user.revokeToken());
    }

    // A random token has high entropy. Passwords use the separate PBKDF2 encoder.
    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
