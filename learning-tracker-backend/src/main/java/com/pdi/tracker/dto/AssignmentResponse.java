package com.pdi.tracker.dto;

import com.pdi.tracker.models.AssignmentStatus;

public class AssignmentResponse {

    private Long id;
    private Long learnerId;
    private String learnerName;
    private Long activityId;
    private String activityTitle;
    private String activityTopic;
    private Double plannedHours;
    private AssignmentStatus status;

    public AssignmentResponse() {
    }

    public AssignmentResponse(Long id, Long learnerId, String learnerName, Long activityId,
                              String activityTitle, String activityTopic, Double plannedHours,
                              AssignmentStatus status) {
        this.id = id;
        this.learnerId = learnerId;
        this.learnerName = learnerName;
        this.activityId = activityId;
        this.activityTitle = activityTitle;
        this.activityTopic = activityTopic;
        this.plannedHours = plannedHours;
        this.status = status;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getLearnerId() { return learnerId; }
    public void setLearnerId(Long learnerId) { this.learnerId = learnerId; }
    public String getLearnerName() { return learnerName; }
    public void setLearnerName(String learnerName) { this.learnerName = learnerName; }
    public Long getActivityId() { return activityId; }
    public void setActivityId(Long activityId) { this.activityId = activityId; }
    public String getActivityTitle() { return activityTitle; }
    public void setActivityTitle(String activityTitle) { this.activityTitle = activityTitle; }
    public String getActivityTopic() { return activityTopic; }
    public void setActivityTopic(String activityTopic) { this.activityTopic = activityTopic; }
    public Double getPlannedHours() { return plannedHours; }
    public void setPlannedHours(Double plannedHours) { this.plannedHours = plannedHours; }
    public AssignmentStatus getStatus() { return status; }
    public void setStatus(AssignmentStatus status) { this.status = status; }
}