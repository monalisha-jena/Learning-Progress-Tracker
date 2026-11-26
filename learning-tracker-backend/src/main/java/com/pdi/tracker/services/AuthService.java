package com.pdi.tracker.services;

import com.pdi.tracker.dto.ChangePasswordRequest;
import com.pdi.tracker.dto.LoginRequest;
import com.pdi.tracker.dto.LoginResponse;
import com.pdi.tracker.exception.BadRequestException;
import com.pdi.tracker.exception.ForbiddenException;
import com.pdi.tracker.models.Account;
import com.pdi.tracker.repositories.AccountRepository;
import com.pdi.tracker.security.LoginRateLimiter;
import com.pdi.tracker.util.EmailNormalizer;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final int MAX_EMAIL_ATTEMPTS = 5;
    private static final int MAX_IP_ATTEMPTS = 20;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SessionRegistry sessionRegistry;

    @Autowired
    private LoginRateLimiter loginRateLimiter;

    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    // ── Login ─────────────────────────────────────────
    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest,
                               HttpServletResponse httpResponse) {

        String email = EmailNormalizer.normalize(request.getEmail());
        String emailKey = "email:" + email;
        String ipKey = "ip:" + httpRequest.getRemoteAddr();

        loginRateLimiter.assertNotBlocked(emailKey, MAX_EMAIL_ATTEMPTS);
        loginRateLimiter.assertNotBlocked(ipKey, MAX_IP_ATTEMPTS);

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getPassword()));
        } catch (AuthenticationException ex) {
            loginRateLimiter.recordFailure(emailKey);
            loginRateLimiter.recordFailure(ipKey);
            throw ex;
        }
        loginRateLimiter.clear(emailKey);

        // ── Fresh session id (session fixation protection) ─
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }
        HttpSession session = httpRequest.getSession(true);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        // ── Register so a reset can expire this session ───
        sessionRegistry.registerNewSession(session.getId(), authentication.getPrincipal());

        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new ForbiddenException("Account not found"));

        return new LoginResponse(account.getRole().name(), account.isMustChangePassword(), account.getEmail());
    }

    // ── Change Password ───────────────────────────────
    @Transactional
    public void changePassword(ChangePasswordRequest request, String email, HttpServletRequest httpRequest) {

        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new ForbiddenException("Account not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), account.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }

        if (passwordEncoder.matches(request.getNewPassword(), account.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password");
        }

        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        account.setMustChangePassword(false);
        account.setTempPasswordExpiry(null);
        accountRepository.save(account);

        // ── Rotate the session id ─────────────────────────
        httpRequest.changeSessionId();
    }

    // ── Logout ────────────────────────────────────────
    public void logout(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {

        new SecurityContextLogoutHandler().logout(request, response, authentication);

        Cookie cookie = new Cookie("JSESSIONID", null);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setHttpOnly(true);
        response.addCookie(cookie);
    }

    // ── Expire every active session of one user ───────
    public void invalidateSessions(String email) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails user && user.getUsername().equals(email)) {
                for (SessionInformation info : sessionRegistry.getAllSessions(principal, false)) {
                    info.expireNow();
                }
            }
        }
    }
}