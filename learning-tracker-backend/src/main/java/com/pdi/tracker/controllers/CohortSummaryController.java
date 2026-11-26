package com.pdi.tracker.controllers;

import com.pdi.tracker.dto.CohortSummaryResponse;
import com.pdi.tracker.services.CohortSummaryService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cohort-summary")
@PreAuthorize("hasAuthority('COORDINATOR')")
public class CohortSummaryController {

    @Autowired
    private CohortSummaryService cohortSummaryService;

    // ── Cohort Summary (Coordinator only) ─────────────
    @GetMapping
    public ResponseEntity<CohortSummaryResponse> getSummary() {
        return ResponseEntity.ok(cohortSummaryService.getSummary());
    }
}