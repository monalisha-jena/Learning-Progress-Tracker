package com.pdi.tracker.controllers;

import com.pdi.tracker.dto.AssignmentResponse;
import com.pdi.tracker.dto.CandidateCredentialsResponse;
import com.pdi.tracker.dto.CreateCandidateRequest;
import com.pdi.tracker.dto.LearnerResponse;
import com.pdi.tracker.services.AssignmentService;
import com.pdi.tracker.services.LearnerService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/learners")
@PreAuthorize("hasAuthority('COORDINATOR')")
public class LearnerController {

    @Autowired
    private LearnerService learnerService;

    @Autowired
    private AssignmentService assignmentService;

    // ── Get All Learners (Coordinator only) ───────────
    @GetMapping
    public ResponseEntity<List<LearnerResponse>> getAllLearners() {
        return ResponseEntity.ok(learnerService.getAllLearners());
    }

    // ── Create Candidate (Coordinator only) ───────────
    @PostMapping
    public ResponseEntity<CandidateCredentialsResponse> createCandidate(
            @RequestBody @Valid CreateCandidateRequest request) {
        CandidateCredentialsResponse response = learnerService.createCandidate(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    // ── Reset Password (Coordinator only) ─────────────
    @PostMapping("/{id}/reset-password")
    public ResponseEntity<CandidateCredentialsResponse> resetPassword(@PathVariable Long id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(learnerService.resetPassword(id));
    }

    // ── Learner Progress (Coordinator only) ───────────
    @GetMapping("/{id}/assignments")
    public ResponseEntity<List<AssignmentResponse>> getLearnerAssignments(@PathVariable Long id) {
        return ResponseEntity.ok(assignmentService.getAssignmentsByLearner(id));
    }
}