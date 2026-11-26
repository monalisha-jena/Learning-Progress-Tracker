package com.pdi.tracker.dto;

public class LearnerResponse {

    private Long id;
    private String name;
    private String cohort;
    private String email;

    public LearnerResponse() {
    }

    public LearnerResponse(Long id, String name, String cohort, String email) {
        this.id = id;
        this.name = name;
        this.cohort = cohort;
        this.email = email;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCohort() { return cohort; }
    public void setCohort(String cohort) { this.cohort = cohort; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}