package com.pdi.tracker.security;

import com.pdi.tracker.models.Account;
import com.pdi.tracker.repositories.AccountRepository;
import com.pdi.tracker.util.EmailNormalizer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private AccountRepository accountRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        Account account = accountRepository.findByEmail(EmailNormalizer.normalize(email))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));

        boolean tempPasswordExpired = account.isMustChangePassword()
                && account.getTempPasswordExpiry() != null
                && LocalDateTime.now().isAfter(account.getTempPasswordExpiry());

        return User.withUsername(account.getEmail())
                .password(account.getPasswordHash())
                .authorities(account.getRole().name())
                .credentialsExpired(tempPasswordExpired)
                .build();
    }
}