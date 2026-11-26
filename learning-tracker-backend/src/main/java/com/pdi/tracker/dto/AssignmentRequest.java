package com.pdi.tracker.dto;

import jakarta.validation.constraints.NotNull;

public class AssignmentRequest {

    @NotNull(message = "Learner ID must not be null")
    private Long learnerId;

    @NotNull(message = "Activity ID must not be null")
    private Long activityId;

    public AssignmentRequest() {
    }

    public Long getLearnerId() { return learnerId; }
    public void setLearnerId(Long learnerId) { this.learnerId = learnerId; }
    public Long getActivityId() { return activityId; }
    public void setActivityId(Long activityId) { this.activityId = activityId; }
}