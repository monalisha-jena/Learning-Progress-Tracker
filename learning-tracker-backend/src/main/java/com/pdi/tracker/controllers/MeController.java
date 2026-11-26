package com.pdi.tracker.controllers;

import com.pdi.tracker.dto.AssignmentResponse;
import com.pdi.tracker.services.AssignmentService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    @Autowired
    private AssignmentService assignmentService;

    // ── My Training (Candidate only, identity from session) ─
    @PreAuthorize("hasAuthority('CANDIDATE')")
    @GetMapping("/assignments")
    public ResponseEntity<List<AssignmentResponse>> getMyAssignments(Authentication authentication) {
        return ResponseEntity.ok(assignmentService.getMyAssignments(authentication.getName()));
    }
}