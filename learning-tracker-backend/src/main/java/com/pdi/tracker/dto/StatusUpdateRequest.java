package com.pdi.tracker.dto;

import com.pdi.tracker.models.AssignmentStatus;
import jakarta.validation.constraints.NotNull;

public class StatusUpdateRequest {

    @NotNull(message = "Status must not be null")
    private AssignmentStatus status;

    public StatusUpdateRequest() {
    }

    public AssignmentStatus getStatus() { return status; }
    public void setStatus(AssignmentStatus status) { this.status = status; }
}