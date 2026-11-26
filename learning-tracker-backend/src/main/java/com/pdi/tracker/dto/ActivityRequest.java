package com.pdi.tracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class ActivityRequest {

    @NotBlank(message = "Title must not be empty")
    @Size(max = 100, message = "Title must be at most 100 characters")
    private String title;

    @NotBlank(message = "Topic must not be empty")
    @Size(max = 100, message = "Topic must be at most 100 characters")
    private String topic;

    @NotNull(message = "Planned hours must not be null")
    @Positive(message = "Planned hours must be greater than zero")
    private Double plannedHours;

    public ActivityRequest() {
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public Double getPlannedHours() { return plannedHours; }
    public void setPlannedHours(Double plannedHours) { this.plannedHours = plannedHours; }
}