package com.mcloud.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.AuthResponse register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/verify-email")
    public Map<String, String> verifyEmail(@RequestParam("token") String token) {
        authService.verifyEmail(token);
        return Map.of("status", "verified");
    }

    @GetMapping("/companies/suggest")
    public List<AuthDtos.CompanySuggestion> suggestCompanies(@RequestParam(value = "q", defaultValue = "") String q) {
        return authService.suggestCompanies(q);
    }

    @GetMapping("/me")
    public AuthDtos.UserProfile me() {
        return authService.getProfile(SecurityUtils.currentUser());
    }
}
