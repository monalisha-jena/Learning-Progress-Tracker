package com.pdi.tracker.security;

import com.pdi.tracker.models.Account;
import com.pdi.tracker.repositories.AccountRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;

// NOT annotated with @Component on purpose: it is created in SecurityConfig
// so it only runs inside the security filter chain.
public class FirstLoginFilter extends OncePerRequestFilter {

    private final AccountRepository accountRepository;

    public FirstLoginFilter(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {

            Account account = accountRepository.findByEmail(auth.getName()).orElse(null);

            if (account == null) {
                endSession(request);
                writeError(response, 401, "Unauthorized", "Authentication required. Please sign in", null);
                return;
            }

            if (account.isMustChangePassword()) {

                if (account.getTempPasswordExpiry() != null
                        && LocalDateTime.now().isAfter(account.getTempPasswordExpiry())) {
                    endSession(request);
                    writeError(response, 401, "Unauthorized",
                            "Your temporary password has expired. Ask your coordinator to reset it", null);
                    return;
                }

                String path = request.getRequestURI();
                boolean allowed = path.equals("/api/v1/auth/change-password")
                        || path.equals("/api/v1/auth/logout");

                if (!allowed) {
                    writeError(response, 403, "Forbidden",
                            "You must change your temporary password before continuing",
                            "PASSWORD_CHANGE_REQUIRED");
                    return;
                }
            }
        }

        chain.doFilter(request, response);
    }

    private void endSession(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    private void writeError(HttpServletResponse response, int status, String error,
                            String message, String code) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String body = "{\"status\":" + status + ",\"error\":\"" + error + "\",\"message\":\"" + message + "\""
                + (code != null ? ",\"code\":\"" + code + "\"" : "") + "}";
        response.getWriter().write(body);
    }
}