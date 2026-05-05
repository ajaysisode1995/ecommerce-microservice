package com.ecommerce.userservice.dto;

import com.ecommerce.userservice.entity.User;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

public class UserDtos {

    @Data
    public static class RegisterRequest {
        @NotBlank(message = "First name is required")
        @Size(min = 2, max = 100)
        private String firstName;

        @NotBlank(message = "Last name is required")
        @Size(min = 2, max = 100)
        private String lastName;

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$",
                 message = "Password must contain uppercase, lowercase, digit, and special character")
        private String password;

        @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$", message = "Valid phone number required")
        private String phoneNumber;
    }

    @Data
    public static class LoginRequest {
        @NotBlank @Email
        private String email;

        @NotBlank
        private String password;
    }

    @Data
    public static class UpdateProfileRequest {
        @Size(min = 2, max = 100)
        private String firstName;

        @Size(min = 2, max = 100)
        private String lastName;

        @Pattern(regexp = "^\\+?[1-9]\\d{1,14}$")
        private String phoneNumber;
    }

    @Data
    public static class ChangePasswordRequest {
        @NotBlank
        private String currentPassword;

        @NotBlank
        @Size(min = 8)
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$")
        private String newPassword;
    }

    @Data
    public static class PasswordResetRequest {
        @NotBlank @Email
        private String email;
    }

    @Data
    public static class ResetPasswordConfirmRequest {
        @NotBlank
        private String token;

        @NotBlank
        @Size(min = 8)
        private String newPassword;
    }

    @Data @Builder
    public static class UserResponse {
        private UUID id;
        private String firstName;
        private String lastName;
        private String email;
        private String phoneNumber;
        private User.Role role;
        private User.UserStatus status;
        private boolean emailVerified;

        @JsonFormat(shape = JsonFormat.Shape.STRING)
        private Instant createdAt;

        @JsonFormat(shape = JsonFormat.Shape.STRING)
        private Instant lastLoginAt;
    }

    @Data @Builder
    public static class AuthResponse {
        private String accessToken;
        private String refreshToken;
        private String tokenType;
        private long expiresIn;
        private UserResponse user;
    }

    @Data @Builder
    public static class PagedUserResponse {
        private java.util.List<UserResponse> users;
        private long totalElements;
        private int totalPages;
        private int currentPage;
        private int pageSize;
    }
}