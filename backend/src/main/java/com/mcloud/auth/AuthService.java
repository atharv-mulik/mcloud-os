package com.mcloud.auth;

import com.mcloud.audit.AuditService;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.crm.CrmRecord;
import com.mcloud.crm.CrmRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final ContactRepository contactRepository;
    private final EmailVerificationRepository verificationRepository;
    private final CrmRecordRepository crmRecordRepository;
    private final SequenceGeneratorService sequenceGenerator;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;

    @Value("${mcloud.security.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${mcloud.security.lockout-minutes:15}")
    private int lockoutMinutes;

    @Value("${mcloud.security.require-email-verification:false}")
    private boolean requireEmailVerification;

    public AuthService(UserRepository userRepository,
                       AccountRepository accountRepository,
                       ContactRepository contactRepository,
                       EmailVerificationRepository verificationRepository,
                       CrmRecordRepository crmRecordRepository,
                       SequenceGeneratorService sequenceGenerator,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.contactRepository = contactRepository;
        this.verificationRepository = verificationRepository;
        this.crmRecordRepository = crmRecordRepository;
        this.sequenceGenerator = sequenceGenerator;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", "An account with this email already exists.");
        }

        // Link to existing account if chosen from CRM/Account suggestions (FR-AUTH-05)
        Account account;
        if (req.existingAccountId() != null) {
            account = accountRepository.findById(req.existingAccountId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ACCOUNT", "Selected company account not found."));
        } else {
            account = new Account();
            account.setCompanyName(req.company().trim());
            account.setEmailDomain(extractDomain(normalizedEmail));
            account.setIndustry(req.industry());
            account.setAddress(req.address());
            account.setState(req.state().trim());
            account = accountRepository.save(account);
        }

        Contact contact = new Contact();
        contact.setAccountId(account.getId());
        contact.setFirstName(req.firstName().trim());
        contact.setLastName(req.lastName().trim());
        contact.setEmail(normalizedEmail);
        contact.setPhone(req.phone().trim());
        contact.setMobile(req.mobile());
        contact.setJobRole("Primary Contact");
        contact.setDefaultRights("EDITOR");
        contact = contactRepository.save(contact);

        User user = new User();
        user.setAccountId(account.getId());
        user.setContactId(contact.getId());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.CUSTOMER_EDITOR);
        user.setEmailVerified(!requireEmailVerification);
        user = userRepository.save(user);

        EmailVerification verification = new EmailVerification();
        verification.setUserId(user.getId());
        verification.setToken(UUID.randomUUID().toString());
        verification.setExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        verificationRepository.save(verification);

        // Create CRM Account Registration record (FR-AUTH-06)
        CrmRecord crm = new CrmRecord();
        crm.setQuoteId(sequenceGenerator.nextCrmQuoteId());
        crm.setAccountId(account.getId());
        crm.setContactId(contact.getId());
        crm.setRecordType("Account Registration");
        crm.setCustomerName(contact.getFullName());
        crm.setCompany(account.getCompanyName());
        crm.setEmail(normalizedEmail);
        crm.setStatus("Registered");
        crm.setStage("New Lead");
        crm.setRoute("sales");
        crm.setNextFollowUp(LocalDate.now());
        crm.setRfqOrigin("CUSTOMER_DRIVEN");
        crm.setRfqOriginSource("MCLOUD");
        crmRecordRepository.save(crm);

        auditService.record("USER", user.getId(), "REGISTER", user.getId(), contact.getFullName(),
                null, Map.of("email", normalizedEmail, "accountId", account.getId().toString()));

        String token = jwtService.generateAccessToken(user);
        AuthDtos.UserProfile profile = new AuthDtos.UserProfile(
                user.getId(), account.getId(), contact.getId(),
                user.getEmail(), contact.getFullName(), account.getCompanyName(),
                user.getRole(), user.isEmailVerified()
        );
        return new AuthDtos.AuthResponse(token, profile, crm.getQuoteId(), verification.getToken());
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid username or password"));

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED",
                    "Account temporarily locked due to repeated failed attempts. Please try again later.");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= maxFailedAttempts) {
                user.setLockedUntil(Instant.now().plus(lockoutMinutes, ChronoUnit.MINUTES));
            }
            userRepository.save(user);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid username or password");
        }

        if (requireEmailVerification && !user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED", "Please verify your email address before signing in.");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        String fullName = user.getEmail();
        String companyName = "PrintForm / MCLOUD";
        if (user.getContactId() != null) {
            fullName = contactRepository.findById(user.getContactId())
                    .map(Contact::getFullName)
                    .orElse(fullName);
        }
        if (user.getAccountId() != null) {
            companyName = accountRepository.findById(user.getAccountId())
                    .map(Account::getCompanyName)
                    .orElse(companyName);
        }

        String token = jwtService.generateAccessToken(user);
        AuthDtos.UserProfile profile = new AuthDtos.UserProfile(
                user.getId(), user.getAccountId(), user.getContactId(),
                user.getEmail(), fullName, companyName,
                user.getRole(), user.isEmailVerified()
        );
        return new AuthDtos.AuthResponse(token, profile, null, null);
    }

    @Transactional
    public void verifyEmail(String token) {
        EmailVerification verification = verificationRepository.findByToken(token)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", "Verification token is invalid."));
        if (verification.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EXPIRED_TOKEN", "Verification token has expired.");
        }
        User user = userRepository.findById(verification.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        user.setEmailVerified(true);
        userRepository.save(user);
        verification.setVerifiedAt(Instant.now());
        verificationRepository.save(verification);
    }

    public List<AuthDtos.CompanySuggestion> suggestCompanies(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return accountRepository.searchSuggestions(query.trim(), PageRequest.of(0, 12)).stream()
                .map(a -> new AuthDtos.CompanySuggestion(a.getId(), a.getCompanyName(), a.getEmailDomain()))
                .toList();
    }

    public AuthDtos.UserProfile getProfile(AuthenticatedUser authUser) {
        User user = userRepository.findById(authUser.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        String fullName = user.getEmail();
        String companyName = "PrintForm / MCLOUD";
        if (user.getContactId() != null) {
            fullName = contactRepository.findById(user.getContactId()).map(Contact::getFullName).orElse(fullName);
        }
        if (user.getAccountId() != null) {
            companyName = accountRepository.findById(user.getAccountId()).map(Account::getCompanyName).orElse(companyName);
        }
        return new AuthDtos.UserProfile(
                user.getId(), user.getAccountId(), user.getContactId(),
                user.getEmail(), fullName, companyName,
                user.getRole(), user.isEmailVerified()
        );
    }

    private String extractDomain(String email) {
        int idx = email.indexOf('@');
        return idx >= 0 ? email.substring(idx + 1) : "";
    }
}
