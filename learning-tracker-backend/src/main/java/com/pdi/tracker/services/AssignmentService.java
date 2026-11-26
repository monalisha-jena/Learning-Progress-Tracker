package com.pdi.tracker.services;

import com.pdi.tracker.dto.AssignmentRequest;
import com.pdi.tracker.dto.AssignmentResponse;
import com.pdi.tracker.exception.DuplicateResourceException;
import com.pdi.tracker.exception.ForbiddenException;
import com.pdi.tracker.exception.ResourceNotFoundException;
import com.pdi.tracker.models.*;
import com.pdi.tracker.repositories.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AssignmentService {

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private LearnerRepository learnerRepository;

    @Autowired
    private ActivityRepository activityRepository;

    @Autowired
    private AccountRepository accountRepository;

    // ── Create Assignment (Coordinator) ───────────────
    @Transactional
    public AssignmentResponse createAssignment(AssignmentRequest request) {

        Learner learner = learnerRepository.findById(request.getLearnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found with ID " + request.getLearnerId()));

        Activity activity = activityRepository.findById(request.getActivityId())
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found with ID " + request.getActivityId()));

        if (assignmentRepository.existsByLearnerIdAndActivityId(learner.getId(), activity.getId())) {
            throw new DuplicateResourceException("This activity is already assigned to this learner");
        }

        Assignment assignment = new Assignment(learner, activity);
        assignment.setStatus(AssignmentStatus.NOT_STARTED);
        assignmentRepository.save(assignment);

        return mapToAssignmentResponse(assignment);
    }

    // ── Get Assignments By Learner (Coordinator) ──────
    public List<AssignmentResponse> getAssignmentsByLearner(Long learnerId) {

        if (!learnerRepository.existsById(learnerId)) {
            throw new ResourceNotFoundException("Learner not found with ID " + learnerId);
        }

        return mapAll(assignmentRepository.findByLearnerId(learnerId));
    }

    // ── Get My Assignments (identity from session) ────
    public List<AssignmentResponse> getMyAssignments(String email) {

        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new ForbiddenException("Account not found"));

        Learner learner = learnerRepository.findByAccountId(account.getId())
                .orElseThrow(() -> new ForbiddenException("Only candidates have assigned training"));

        return mapAll(assignmentRepository.findByLearnerId(learner.getId()));
    }

    // ── Update Status (owner candidate or coordinator) ─
    @Transactional
    public AssignmentResponse updateStatus(Long assignmentId, AssignmentStatus status, String email) {

        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found with ID " + assignmentId));

        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new ForbiddenException("Account not found"));

        // ── Candidates may only touch their own assignments ─
        if (account.getRole() == Role.CANDIDATE) {
            Learner own = learnerRepository.findByAccountId(account.getId())
                    .orElseThrow(() -> new ForbiddenException("Learner profile not found"));

            if (!own.getId().equals(assignment.getLearner().getId())) {
                throw new ForbiddenException("You can only update your own assignments");
            }
        }

        assignment.setStatus(status);
        assignmentRepository.save(assignment);

        return mapToAssignmentResponse(assignment);
    }

    // ── Private Helpers ───────────────────────────────
    private List<AssignmentResponse> mapAll(List<Assignment> assignments) {
        List<AssignmentResponse> responses = new ArrayList<>();
        for (Assignment assignment : assignments) {
            responses.add(mapToAssignmentResponse(assignment));
        }
        return responses;
    }

    private AssignmentResponse mapToAssignmentResponse(Assignment assignment) {
        return new AssignmentResponse(
                assignment.getId(),
                assignment.getLearner().getId(),
                assignment.getLearner().getName(),
                assignment.getActivity().getId(),
                assignment.getActivity().getTitle(),
                assignment.getActivity().getTopic(),
                assignment.getActivity().getPlannedHours(),
                assignment.getStatus()
        );
    }
}