package com.pdi.tracker.services;

import com.pdi.tracker.dto.CandidateCredentialsResponse;
import com.pdi.tracker.dto.CreateCandidateRequest;
import com.pdi.tracker.dto.LearnerResponse;
import com.pdi.tracker.exception.DuplicateResourceException;
import com.pdi.tracker.exception.ResourceNotFoundException;
import com.pdi.tracker.models.Account;
import com.pdi.tracker.models.Learner;
import com.pdi.tracker.models.Role;
import com.pdi.tracker.repositories.AccountRepository;
import com.pdi.tracker.repositories.LearnerRepository;
import com.pdi.tracker.util.EmailNormalizer;
import com.pdi.tracker.util.PasswordGenerator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class LearnerService {

    private static final long TEMP_PASSWORD_HOURS = 24;

    @Autowired
    private LearnerRepository learnerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthService authService;

    // ── Get All Learners ──────────────────────────────
    public List<LearnerResponse> getAllLearners() {

        List<Learner> learners = learnerRepository.findAll();
        List<LearnerResponse> responses = new ArrayList<>();

        for (Learner learner : learners) {
            responses.add(mapToLearnerResponse(learner));
        }

        return responses;
    }

    // ── Create Candidate (Account + Learner) ──────────
    @Transactional
    public CandidateCredentialsResponse createCandidate(CreateCandidateRequest request) {

        String email = EmailNormalizer.normalize(request.getEmail());

        if (accountRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("A user with this email already exists");
        }

        String temporaryPassword = PasswordGenerator.generate();
        LocalDateTime expiry = LocalDateTime.now().plusHours(TEMP_PASSWORD_HOURS);

        Account account = new Account(email, passwordEncoder.encode(temporaryPassword),
                Role.CANDIDATE, true, expiry);
        accountRepository.save(account);

        Learner learner = new Learner(request.getName().trim(), request.getCohort().trim(), account);
        learnerRepository.save(learner);

        return new CandidateCredentialsResponse(learner.getId(), learner.getName(), learner.getCohort(),
                email, temporaryPassword, expiry);
    }

    // ── Reset Password (Coordinator issues new temp) ──
    @Transactional
    public CandidateCredentialsResponse resetPassword(Long learnerId) {

        Learner learner = learnerRepository.findById(learnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found with ID " + learnerId));

        Account account = learner.getAccount();
        String temporaryPassword = PasswordGenerator.generate();
        LocalDateTime expiry = LocalDateTime.now().plusHours(TEMP_PASSWORD_HOURS);

        account.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        account.setMustChangePassword(true);
        account.setTempPasswordExpiry(expiry);
        accountRepository.save(account);

        // ── Kick out any active sessions of this candidate ─
        authService.invalidateSessions(account.getEmail());

        return new CandidateCredentialsResponse(learner.getId(), learner.getName(), learner.getCohort(),
                account.getEmail(), temporaryPassword, expiry);
    }

    // ── Private Helper ────────────────────────────────
    private LearnerResponse mapToLearnerResponse(Learner learner) {
        return new LearnerResponse(
                learner.getId(),
                learner.getName(),
                learner.getCohort(),
                learner.getAccount().getEmail()
        );
    }
}