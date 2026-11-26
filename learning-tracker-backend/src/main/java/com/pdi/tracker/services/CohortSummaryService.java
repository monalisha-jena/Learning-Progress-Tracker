package com.pdi.tracker.services;

import com.pdi.tracker.dto.CohortSummaryResponse;
import com.pdi.tracker.models.AssignmentStatus;
import com.pdi.tracker.repositories.AssignmentRepository;
import com.pdi.tracker.repositories.LearnerRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CohortSummaryService {

    @Autowired
    private LearnerRepository learnerRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    // ── Cohort Summary (always calculated from saved data) ─
    public CohortSummaryResponse getSummary() {
        return new CohortSummaryResponse(
                learnerRepository.count(),
                assignmentRepository.count(),
                assignmentRepository.countByStatus(AssignmentStatus.COMPLETED),
                assignmentRepository.countByStatus(AssignmentStatus.IN_PROGRESS),
                assignmentRepository.countByStatus(AssignmentStatus.NOT_STARTED)
        );
    }
}