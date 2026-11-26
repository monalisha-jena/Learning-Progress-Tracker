package com.pdi.tracker.services;

import com.pdi.tracker.dto.AssignmentRequest;
import com.pdi.tracker.dto.AssignmentResponse;
import com.pdi.tracker.exception.DuplicateResourceException;
import com.pdi.tracker.exception.ForbiddenException;
import com.pdi.tracker.exception.ResourceNotFoundException;
import com.pdi.tracker.models.*;
import com.pdi.tracker.repositories.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest {

    @Mock private AssignmentRepository assignmentRepository;
    @Mock private LearnerRepository learnerRepository;
    @Mock private ActivityRepository activityRepository;
    @Mock private AccountRepository accountRepository;

    @InjectMocks private AssignmentService assignmentService;

    private Learner learner(Long id) {
        Learner learner = new Learner("Learner " + id, "Cohort 1", new Account());
        learner.setId(id);
        return learner;
    }

    private Activity activity(Long id) {
        Activity activity = new Activity("Activity " + id, "Topic", 4.0);
        activity.setId(id);
        return activity;
    }

    private Account account(Long id, Role role) {
        Account account = new Account("user" + id + "@example.com", "hash", role, false, null);
        account.setId(id);
        return account;
    }

    private AssignmentRequest request(Long learnerId, Long activityId) {
        AssignmentRequest request = new AssignmentRequest();
        request.setLearnerId(learnerId);
        request.setActivityId(activityId);
        return request;
    }

    @Test
    void createAssignment_duplicate_throwsConflict() {
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(learner(1L)));
        when(activityRepository.findById(2L)).thenReturn(Optional.of(activity(2L)));
        when(assignmentRepository.existsByLearnerIdAndActivityId(1L, 2L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> assignmentService.createAssignment(request(1L, 2L)));
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void createAssignment_unknownLearner_throwsNotFound() {
        when(learnerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> assignmentService.createAssignment(request(99L, 2L)));
    }

    @Test
    void createAssignment_unknownActivity_throwsNotFound() {
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(learner(1L)));
        when(activityRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> assignmentService.createAssignment(request(1L, 99L)));
    }

    @Test
    void createAssignment_valid_startsAsNotStarted() {
        when(learnerRepository.findById(1L)).thenReturn(Optional.of(learner(1L)));
        when(activityRepository.findById(2L)).thenReturn(Optional.of(activity(2L)));
        when(assignmentRepository.existsByLearnerIdAndActivityId(1L, 2L)).thenReturn(false);

        AssignmentResponse response = assignmentService.createAssignment(request(1L, 2L));

        assertEquals(AssignmentStatus.NOT_STARTED, response.getStatus());
        verify(assignmentRepository).save(any(Assignment.class));
    }

    @Test
    void updateStatus_otherCandidatesAssignment_throwsForbidden() {
        Account candidate = account(10L, Role.CANDIDATE);
        Assignment assignment = new Assignment(learner(2L), activity(1L));

        when(assignmentRepository.findById(5L)).thenReturn(Optional.of(assignment));
        when(accountRepository.findByEmail(candidate.getEmail())).thenReturn(Optional.of(candidate));
        when(learnerRepository.findByAccountId(10L)).thenReturn(Optional.of(learner(1L)));

        assertThrows(ForbiddenException.class,
                () -> assignmentService.updateStatus(5L, AssignmentStatus.COMPLETED, candidate.getEmail()));
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void updateStatus_ownAssignment_updates() {
        Account candidate = account(10L, Role.CANDIDATE);
        Assignment assignment = new Assignment(learner(1L), activity(1L));

        when(assignmentRepository.findById(5L)).thenReturn(Optional.of(assignment));
        when(accountRepository.findByEmail(candidate.getEmail())).thenReturn(Optional.of(candidate));
        when(learnerRepository.findByAccountId(10L)).thenReturn(Optional.of(learner(1L)));

        AssignmentResponse response =
                assignmentService.updateStatus(5L, AssignmentStatus.IN_PROGRESS, candidate.getEmail());

        assertEquals(AssignmentStatus.IN_PROGRESS, response.getStatus());
        verify(assignmentRepository).save(assignment);
    }

    @Test
    void updateStatus_coordinator_canUpdateAnyAssignment() {
        Account coordinator = account(1L, Role.COORDINATOR);
        Assignment assignment = new Assignment(learner(3L), activity(1L));

        when(assignmentRepository.findById(5L)).thenReturn(Optional.of(assignment));
        when(accountRepository.findByEmail(coordinator.getEmail())).thenReturn(Optional.of(coordinator));

        AssignmentResponse response =
                assignmentService.updateStatus(5L, AssignmentStatus.COMPLETED, coordinator.getEmail());

        assertEquals(AssignmentStatus.COMPLETED, response.getStatus());
    }

    @Test
    void updateStatus_unknownAssignment_throwsNotFound() {
        when(assignmentRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> assignmentService.updateStatus(404L, AssignmentStatus.COMPLETED, "x@example.com"));
    }
}