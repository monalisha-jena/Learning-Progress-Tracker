package com.pdi.tracker.services;

import com.pdi.tracker.dto.CandidateCredentialsResponse;
import com.pdi.tracker.dto.CreateCandidateRequest;
import com.pdi.tracker.exception.DuplicateResourceException;
import com.pdi.tracker.exception.ResourceNotFoundException;
import com.pdi.tracker.models.Account;
import com.pdi.tracker.models.Learner;
import com.pdi.tracker.models.Role;
import com.pdi.tracker.repositories.AccountRepository;
import com.pdi.tracker.repositories.LearnerRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LearnerServiceTest {

    @Mock private LearnerRepository learnerRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthService authService;

    @InjectMocks private LearnerService learnerService;

    private CreateCandidateRequest request(String email) {
        CreateCandidateRequest request = new CreateCandidateRequest();
        request.setName("Test Learner");
        request.setEmail(email);
        request.setCohort("Cohort 1");
        return request;
    }

    @Test
    void createCandidate_duplicateEmail_throwsConflict() {
        when(accountRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> learnerService.createCandidate(request("  TEST@Example.com ")));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void createCandidate_valid_hashesTemporaryPasswordAndRequiresChange() {
        when(accountRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("HASHED");

        CandidateCredentialsResponse response = learnerService.createCandidate(request("Test@Example.com"));

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(captor.capture());
        Account saved = captor.getValue();

        assertEquals("test@example.com", saved.getEmail());
        assertEquals("HASHED", saved.getPasswordHash());
        assertEquals(Role.CANDIDATE, saved.getRole());
        assertTrue(saved.isMustChangePassword());
        assertTrue(saved.getTempPasswordExpiry().isAfter(LocalDateTime.now().plusHours(23)));

        assertNotNull(response.getTemporaryPassword());
        assertNotEquals("HASHED", response.getTemporaryPassword());
    }

    @Test
    void resetPassword_unknownLearner_throwsNotFound() {
        when(learnerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> learnerService.resetPassword(99L));
    }

    @Test
    void resetPassword_issuesNewTempPasswordAndInvalidatesSessions() {
        Account account = new Account("kid@example.com", "OLD", Role.CANDIDATE, false, null);
        Learner learner = new Learner("Kid", "Cohort 1", account);
        learner.setId(7L);

        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(passwordEncoder.encode(anyString())).thenReturn("NEWHASH");

        CandidateCredentialsResponse response = learnerService.resetPassword(7L);

        assertEquals("NEWHASH", account.getPasswordHash());
        assertTrue(account.isMustChangePassword());
        assertNotNull(response.getTemporaryPassword());
        verify(authService).invalidateSessions("kid@example.com");
    }
}