package com.pdi.tracker.controllers;

import com.pdi.tracker.dto.ActivityRequest;
import com.pdi.tracker.dto.ActivityResponse;
import com.pdi.tracker.services.ActivityService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/activities")
public class ActivityController {

    @Autowired
    private ActivityService activityService;

    // ── Get All Activities (any signed-in user) ───────
    @GetMapping
    public ResponseEntity<List<ActivityResponse>> getAllActivities() {
        return ResponseEntity.ok(activityService.getAllActivities());
    }

    // ── Create Activity (Coordinator only) ────────────
    @PreAuthorize("hasAuthority('COORDINATOR')")
    @PostMapping
    public ResponseEntity<ActivityResponse> createActivity(@RequestBody @Valid ActivityRequest request) {
        ActivityResponse response = activityService.createActivity(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ── Update Activity (Coordinator only) ────────────
    @PreAuthorize("hasAuthority('COORDINATOR')")
    @PutMapping("/{id}")
    public ResponseEntity<ActivityResponse> updateActivity(@PathVariable Long id,
                                                           @RequestBody @Valid ActivityRequest request) {
        return ResponseEntity.ok(activityService.updateActivity(id, request));
    }
}