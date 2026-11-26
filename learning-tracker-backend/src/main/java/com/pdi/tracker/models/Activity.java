package com.pdi.tracker.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "activities")
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Title must not be empty")
    @Size(max = 100, message = "Title must be at most 100 characters")
    @Column(nullable = false)
    private String title;

    @NotBlank(message = "Topic must not be empty")
    @Size(max = 100, message = "Topic must be at most 100 characters")
    @Column(nullable = false)
    private String topic;

    @NotNull(message = "Planned hours must not be null")
    @Positive(message = "Planned hours must be greater than zero")
    @Column(name = "planned_hours", nullable = false)
    private Double plannedHours;

    public Activity() {
    }

    public Activity(String title, String topic, Double plannedHours) {
        this.title = title;
        this.topic = topic;
        this.plannedHours = plannedHours;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public Double getPlannedHours() { return plannedHours; }
    public void setPlannedHours(Double plannedHours) { this.plannedHours = plannedHours; }

    @Override
    public String toString() {
        return "Activity [id=" + id + ", title=" + title + ", topic=" + topic
                + ", plannedHours=" + plannedHours + "]";
    }
}