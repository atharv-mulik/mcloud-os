package com.mcloud.auth;

import com.mcloud.audit.AuditService;
import com.mcloud.common.ApiException;
import com.mcloud.common.SequenceGeneratorService;
import com.mcloud.crm.CrmRecord;
import com.mcloud.crm.CrmRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private ContactRepository contactRepository;
    @Mock private EmailVerificationRepository verificationRepository;
    @Mock private CrmRecordRepository crmRecordRepository;
    @Mock private SequenceGeneratorService sequenceGenerator;
    @Mock private AuditService auditService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        jwtService = new JwtService("test-secret-key-must-be-at-least-64-bytes-long-for-hs256-signing-123456", 3600);
        authService = new AuthService(
                userRepository, accountRepository, contactRepository,
                verificationRepository, crmRecordRepository, sequenceGenerator,
                passwordEncoder, jwtService, auditService
        );
    }

    @Test
    void registerCreatesAccountContactUserAndCrmLead() {
        var req = new AuthDtos.RegisterRequest(
                "Alice", "Smith", "alice@acmemed.com", "+1 404 555 0100",
                null, "Acme Medical", null, "Medical", "100 Main St", "GA", "StrongPass123!"
        );

        when(userRepository.existsByEmailIgnoreCase("alice@acmemed.com")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> {
            Account a = inv.getArgument(0);
            setField(a, "id", UUID.randomUUID());
            return a;
        });
        when(contactRepository.save(any(Contact.class))).thenAnswer(inv -> {
            Contact c = inv.getArgument(0);
            setField(c, "id", UUID.randomUUID());
            return c;
        });
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            setField(u, "id", UUID.randomUUID());
            return u;
        });
        when(sequenceGenerator.nextCrmQuoteId()).thenReturn("PF101000");

        var res = authService.register(req);

        assertNotNull(res.accessToken());
        assertEquals("PF101000", res.crmQuoteId());
        assertEquals(Role.CUSTOMER_EDITOR, res.user().role());
        assertEquals("Acme Medical", res.user().companyName());

        ArgumentCaptor<CrmRecord> crmCaptor = ArgumentCaptor.forClass(CrmRecord.class);
        verify(crmRecordRepository).save(crmCaptor.capture());
        assertEquals("Account Registration", crmCaptor.getValue().getRecordType());
        assertEquals("Registered", crmCaptor.getValue().getStatus());
        assertEquals("New Lead", crmCaptor.getValue().getStage());
    }

    @Test
    void loginRejectsInvalidPasswordAndTracksAttempts() {
        User u = new User();
        setField(u, "id", UUID.randomUUID());
        u.setEmail("bob@acmemed.com");
        u.setPasswordHash(passwordEncoder.encode("CorrectPass1!"));
        u.setRole(Role.CUSTOMER_EDITOR);
        u.setEmailVerified(true);

        when(userRepository.findByEmailIgnoreCase("bob@acmemed.com")).thenReturn(Optional.of(u));

        ApiException ex = assertThrows(ApiException.class,
                () -> authService.login(new AuthDtos.LoginRequest("bob@acmemed.com", "WrongPass")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        assertEquals(1, u.getFailedLoginAttempts());
    }

    @Test
    void accountIsolationEnforcesCustomerBoundary() {
        UUID accountA = UUID.randomUUID();
        UUID accountB = UUID.randomUUID();

        var customer = new AuthenticatedUser(UUID.randomUUID(), accountA, UUID.randomUUID(), "a@a.com", Role.CUSTOMER_EDITOR);
        var staff = new AuthenticatedUser(UUID.randomUUID(), null, null, "sales@printform.com", Role.SALES_ENGINEER);

        assertTrue(customer.canAccessAccount(accountA));
        assertFalse(customer.canAccessAccount(accountB));
        assertTrue(staff.canAccessAccount(accountB));
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
