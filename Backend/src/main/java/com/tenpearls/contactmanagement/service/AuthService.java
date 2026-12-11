package com.tenpearls.contactmanagement.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tenpearls.contactmanagement.dto.AuthResponse;
import com.tenpearls.contactmanagement.dto.ChangePasswordRequest;
import com.tenpearls.contactmanagement.dto.LoginRequest;
import com.tenpearls.contactmanagement.dto.RegisterRequest;
import com.tenpearls.contactmanagement.dto.UserResponse;
import com.tenpearls.contactmanagement.entity.User;
import com.tenpearls.contactmanagement.exception.DuplicateResourceException;
import com.tenpearls.contactmanagement.exception.InvalidCredentialsException;
import com.tenpearls.contactmanagement.exception.InvalidRequestException;
import com.tenpearls.contactmanagement.repository.UserRepository;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    // BCrypt only uses the first 72 bytes of a password, and the encoder rejects longer input
    private static final int BCRYPT_MAX_BYTES = 72;
    private static final String PASSWORD_TOO_LONG =
            "Password is too long: it must be at most 72 bytes (non-English characters use more than one byte)";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        String phone = normalizePhone(request.phone());

        if (email == null && phone == null) {
            throw new InvalidRequestException("Provide an email or a phone number");
        }
        if (exceedsBcryptLimit(request.password())) {
            throw new InvalidRequestException(PASSWORD_TOO_LONG);
        }
        if (email != null && userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        if (phone != null && userRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("An account with this phone number already exists");
        }

        User user = new User(email, phone, passwordEncoder.encode(request.password()));
        User saved;
        try {
            saved = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // Two requests registering the same email or phone at the same moment
            throw new DuplicateResourceException("An account with these details already exists");
        }

        log.info("User registered: id={}", saved.getId());
        return jwtService.buildAuthResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        if (exceedsBcryptLimit(request.password())) {
            // Such a password can never match a stored hash
            log.warn("Failed login attempt");
            throw new InvalidCredentialsException("Invalid email/phone or password");
        }

        String identifier = request.identifier().trim();
        Optional<User> found = identifier.contains("@")
                ? userRepository.findByEmail(identifier.toLowerCase(Locale.ROOT))
                : userRepository.findByPhone(identifier);

        User user = found
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> {
                    log.warn("Failed login attempt");
                    return new InvalidCredentialsException("Invalid email/phone or password");
                });

        log.info("User logged in: id={}", user.getId());
        return jwtService.buildAuthResponse(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("User no longer exists"));

        if (exceedsBcryptLimit(request.currentPassword())
                || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidRequestException("Current password is incorrect");
        }
        if (exceedsBcryptLimit(request.newPassword())) {
            throw new InvalidRequestException(PASSWORD_TOO_LONG);
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new InvalidRequestException("New password must be different from the current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        log.info("Password changed: id={}", userId);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("User no longer exists"));
        return new UserResponse(user.getId(), user.getEmail(), user.getPhone(), user.getCreatedAt());
    }

    private boolean exceedsBcryptLimit(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        return phone.trim();
    }
}