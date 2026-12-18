package com.mcloud.website;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class WebsiteDtos {

    public record ContactLeadRequest(
            @NotBlank(message = "Name is required") String name,
            @NotBlank(message = "Work Email is required") @Email(message = "Valid Work Email is required") String email,
            @NotBlank(message = "Program Type is required") String programType,
            @NotBlank(message = "Message is required") String message
    ) {}

    public record NewsletterRequest(
            @NotBlank(message = "Email is required") @Email(message = "Valid Email is required") String email,
            List<String> processes
    ) {}

    public record ResourceCard(
            String slug,
            String title,
            String category,
            String summary,
            String downloadUrl
    ) {}
}
