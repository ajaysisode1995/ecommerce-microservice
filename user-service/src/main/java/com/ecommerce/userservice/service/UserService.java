package com.ecommerce.userservice.service;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.userservice.dto.UserDtos;
import com.ecommerce.userservice.entity.User;
import com.ecommerce.userservice.event.UserEventPublisher;
import com.ecommerce.userservice.repository.UserRepository;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_DURATION_MINUTES = 30;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserEventPublisher eventPublisher;
    private final JwtService jwtService;

    @Transactional
    public UserDtos.UserResponse registerUser(UserDtos.RegisterRequest request) {
        log.info("Registering new user with email={}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException(
                    "User already exists with email: " + request.getEmail(),
                    "USER_EMAIL_DUPLICATE",
                    HttpStatus.CONFLICT);
        }

        if (request.getPhoneNumber() != null &&
                userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new BusinessException(
                    "Phone number already in use",
                    "USER_PHONE_DUPLICATE",
                    HttpStatus.CONFLICT);
        }

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .role(User.Role.CUSTOMER)
                .status(User.UserStatus.PENDING_VERIFICATION)
                .build();

        User savedUser = userRepository.save(user);

        // Publish event asynchronously - non-blocking
        eventPublisher.publishUserRegistered(savedUser);

        log.info("User registered successfully with id={}", savedUser.getId());
        return toResponse(savedUser);
    }

    @Transactional
    @RateLimiter(name = "loginRateLimiter")
    public UserDtos.AuthResponse login(UserDtos.LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail().toLowerCase())
                .orElseThrow(() -> new BusinessException(
                        "Invalid credentials", "INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED));

        if (user.isAccountLocked()) {
            throw new BusinessException(
                    "Account is locked until " + user.getLockedUntil(),
                    "ACCOUNT_LOCKED",
                    HttpStatus.LOCKED);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            handleFailedLogin(user);
            throw new BusinessException(
                    "Invalid credentials", "INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED);
        }

        if (!user.isEmailVerified()) {
            throw new BusinessException(
                    "Email not verified", "EMAIL_NOT_VERIFIED", HttpStatus.FORBIDDEN);
        }

        userRepository.updateLastLogin(user.getId(), Instant.now());

        String accessToken  = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        return UserDtos.AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpiry())
                .user(toResponse(user))
                .build();
    }

    @Transactional(readOnly = true)
    public UserDtos.UserResponse getUserById(UUID userId) {
        return toResponse(findUserById(userId));
    }

    @Transactional
    public UserDtos.UserResponse updateProfile(UUID userId, UserDtos.UpdateProfileRequest request) {
        User user = findUserById(userId);

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName()  != null) user.setLastName(request.getLastName());
        if (request.getPhoneNumber() != null) {
            if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
                throw new BusinessException("Phone number already in use",
                        "USER_PHONE_DUPLICATE", HttpStatus.CONFLICT);
            }
            user.setPhoneNumber(request.getPhoneNumber());
        }

        User updated = userRepository.save(user);
        eventPublisher.publishUserUpdated(updated);

        return toResponse(updated);
    }

    @Transactional
    public void changePassword(UUID userId, UserDtos.ChangePasswordRequest request) {
        User user = findUserById(userId);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect",
                    "WRONG_PASSWORD", HttpStatus.BAD_REQUEST);
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Password changed for userId={}", userId);
    }

    @Transactional
    public void requestPasswordReset(UserDtos.PasswordResetRequest request) {
        userRepository.findByEmail(request.getEmail().toLowerCase()).ifPresent(user -> {
            String resetToken = UUID.randomUUID().toString();
            Instant expiresAt = Instant.now().plus(1, ChronoUnit.HOURS);
            eventPublisher.publishPasswordResetRequested(user, resetToken, expiresAt);
            log.info("Password reset requested for userId={}", user.getId());
        });
        // Always return success - don't leak user existence
    }

    @Transactional
    public void verifyEmail(UUID userId) {
        User user = findUserById(userId);
        userRepository.markEmailVerified(userId);
        eventPublisher.publishEmailVerified(userId, user.getEmail());
        log.info("Email verified for userId={}", userId);
    }

    @Transactional
    public void deleteUser(UUID userId) {
        User user = findUserById(userId);
        user.setStatus(User.UserStatus.DELETED);
        userRepository.save(user);
        eventPublisher.publishUserDeleted(userId, user.getEmail());
        log.info("User deleted (soft) userId={}", userId);
    }

    @Transactional(readOnly = true)
    public Page<UserDtos.UserResponse> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::toResponse);
    }

    // ─── Private helpers ───────────────────────────────────────────

    private void handleFailedLogin(User user) {
        userRepository.incrementFailedLoginAttempts(user.getId());

        int attempts = user.getFailedLoginAttempts() + 1;
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            Instant lockUntil = Instant.now().plus(LOCK_DURATION_MINUTES, ChronoUnit.MINUTES);
            userRepository.lockAccount(user.getId(), lockUntil);
            log.warn("Account locked for userId={} after {} failed attempts", user.getId(), attempts);
        }
    }

    private User findUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(
                        "User not found with id: " + userId,
                        "USER_NOT_FOUND",
                        HttpStatus.NOT_FOUND));
    }

    private UserDtos.UserResponse toResponse(User user) {
        return UserDtos.UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .role(user.getRole())
                .status(user.getStatus())
                .emailVerified(user.isEmailVerified())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }
}