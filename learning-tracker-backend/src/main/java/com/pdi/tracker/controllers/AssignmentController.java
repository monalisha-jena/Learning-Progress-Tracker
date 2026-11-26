package com.pdi.tracker.controllers;

import com.pdi.tracker.dto.AssignmentRequest;
import com.pdi.tracker.dto.AssignmentResponse;
import com.pdi.tracker.dto.StatusUpdateRequest;
import com.pdi.tracker.services.AssignmentService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/assignments")
public class AssignmentController {

    @Autowired
    private AssignmentService assignmentService;

    // ── Create Assignment (Coordinator only) ──────────
    @PreAuthorize("hasAuthority('COORDINATOR')")
    @PostMapping
    public ResponseEntity<AssignmentResponse> createAssignment(@RequestBody @Valid AssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.createAssignment(request));
    }

    // ── Update Status (owner candidate or coordinator) ─
    @PreAuthorize("hasAnyAuthority('COORDINATOR','CANDIDATE')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<AssignmentResponse> updateStatus(@PathVariable Long id,
                                                           @RequestBody @Valid StatusUpdateRequest request,
                                                           Authentication authentication) {
        return ResponseEntity.ok(assignmentService.updateStatus(id, request.getStatus(), authentication.getName()));
    }
}