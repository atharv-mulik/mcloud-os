package com.mcloud.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public class AuthDtos {

    public record RegisterRequest(
            @NotBlank(message = "First Name is required") String firstName,
            @NotBlank(message = "Last Name is required") String lastName,
            @NotBlank(message = "Email Address is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "Phone # is required")
            @Pattern(regexp = "^[+0-9()\\-\\s]{7,25}$", message = "Invalid phone number format") String phone,
            String mobile,
            @NotBlank(message = "Company is required") String company,
            UUID existingAccountId,
            String industry,
            String address,
            @NotBlank(message = "State is required") String state,
            @NotBlank(message = "Password is required")
            @Size(min = 8, message = "Password must be at least 8 characters") String password
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required") String email,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record CompanySuggestion(UUID accountId, String companyName, String emailDomain) {}

    public record UserProfile(
            UUID userId,
            UUID accountId,
            UUID contactId,
            String email,
            String fullName,
            String companyName,
            Role role,
            boolean emailVerified
    ) {}

    public record AuthResponse(
            String accessToken,
            UserProfile user,
            String crmQuoteId,
            String verificationTokenForDev
    ) {}
}
