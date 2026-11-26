package com.pdi.tracker.services;

import com.pdi.tracker.dto.ChangePasswordRequest;
import com.pdi.tracker.dto.LoginRequest;
import com.pdi.tracker.dto.LoginResponse;
import com.pdi.tracker.exception.BadRequestException;
import com.pdi.tracker.exception.TooManyRequestsException;
import com.pdi.tracker.models.Account;
import com.pdi.tracker.models.Role;
import com.pdi.tracker.repositories.AccountRepository;
import com.pdi.tracker.security.LoginRateLimiter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private AccountRepository accountRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private SessionRegistry sessionRegistry;
    @Mock private LoginRateLimiter loginRateLimiter;

    @InjectMocks private AuthService authService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private LoginRequest loginRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    private ChangePasswordRequest changeRequest(String current, String next) {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword(current);
        request.setNewPassword(next);
        return request;
    }

    private UserDetails principal(String email) {
        return User.withUsername(email).password("x").authorities("COORDINATOR").build();
    }

    // ── Login ─────────────────────────────────────────
    @Test
    void login_wrongPassword_recordsFailuresAndRethrows() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThrows(BadCredentialsException.class, () -> authService.login(
                loginRequest("a@example.com", "wrong"), new MockHttpServletRequest(), new MockHttpServletResponse()));

        verify(loginRateLimiter).recordFailure("email:a@example.com");
        verify(loginRateLimiter).recordFailure("ip:127.0.0.1");
        verify(loginRateLimiter, never()).clear(anyString());
    }

    @Test
    void login_whenRateLimited_throwsTooManyRequestsWithoutAuthenticating() {
        doThrow(new TooManyRequestsException("blocked"))
                .when(loginRateLimiter).assertNotBlocked("email:a@example.com", 5);

        assertThrows(TooManyRequestsException.class, () -> authService.login(
                loginRequest("a@example.com", "pw"), new MockHttpServletRequest(), new MockHttpServletResponse()));

        verifyNoInteractions(authenticationManager);
    }

    @Test
    void login_success_returnsRoleClearsFailuresAndRegistersSession() {
        UserDetails principal = principal("a@example.com");
        when(authenticationManager.authenticate(any())).thenReturn(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        when(accountRepository.findByEmail("a@example.com")).thenReturn(
                Optional.of(new Account("a@example.com", "HASH", Role.COORDINATOR, false, null)));

        LoginResponse result = authService.login(
                loginRequest("  A@Example.com ", "pw"), new MockHttpServletRequest(), new MockHttpServletResponse());

        assertEquals("COORDINATOR", result.getRole());
        assertFalse(result.isMustChangePassword());
        verify(loginRateLimiter).clear("email:a@example.com");
        verify(sessionRegistry).registerNewSession(anyString(), eq(principal));
    }

    // ── Change password ───────────────────────────────
    @Test
    void changePassword_wrongCurrentPassword_throwsBadRequest() {
        Account account = new Account("a@example.com", "HASH", Role.CANDIDATE, true, LocalDateTime.now().plusHours(1));
        when(accountRepository.findByEmail("a@example.com")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("wrong", "HASH")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> authService.changePassword(
                changeRequest("wrong", "NewPass123"), "a@example.com", new MockHttpServletRequest()));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void changePassword_sameAsCurrent_throwsBadRequest() {
        Account account = new Account("a@example.com", "HASH", Role.CANDIDATE, true, LocalDateTime.now().plusHours(1));
        when(accountRepository.findByEmail("a@example.com")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("SamePass123", "HASH")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.changePassword(
                changeRequest("SamePass123", "SamePass123"), "a@example.com", new MockHttpServletRequest()));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void changePassword_success_clearsFirstLoginFlagAndRotatesSession() {
        Account account = new Account("a@example.com", "HASH", Role.CANDIDATE, true, LocalDateTime.now().plusHours(5));
        when(accountRepository.findByEmail("a@example.com")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("TempPass1", "HASH")).thenReturn(true);
        when(passwordEncoder.matches("NewPass123", "HASH")).thenReturn(false);
        when(passwordEncoder.encode("NewPass123")).thenReturn("NEWHASH");

        MockHttpServletRequest request = new MockHttpServletRequest();
        String oldSessionId = request.getSession(true).getId();

        authService.changePassword(changeRequest("TempPass1", "NewPass123"), "a@example.com", request);

        assertEquals("NEWHASH", account.getPasswordHash());
        assertFalse(account.isMustChangePassword());
        assertNull(account.getTempPasswordExpiry());
        assertNotEquals(oldSessionId, request.getSession().getId());
        verify(accountRepository).save(account);
    }

    // ── Session invalidation ──────────────────────────
    @Test
    void invalidateSessions_expiresOnlyTheMatchingUsersSessions() {
        UserDetails target = principal("a@example.com");
        UserDetails other = principal("b@example.com");
        SessionInformation targetSession = mock(SessionInformation.class);

        when(sessionRegistry.getAllPrincipals()).thenReturn(List.of(target, other));
        when(sessionRegistry.getAllSessions(target, false)).thenReturn(List.of(targetSession));

        authService.invalidateSessions("a@example.com");

        verify(targetSession).expireNow();
        verify(sessionRegistry, never()).getAllSessions(eq(other), anyBoolean());
    }
}