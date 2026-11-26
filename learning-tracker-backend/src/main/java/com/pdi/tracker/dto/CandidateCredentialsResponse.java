package com.pdi.tracker.dto;

import java.time.LocalDateTime;

public class CandidateCredentialsResponse {

    private Long learnerId;
    private String name;
    private String cohort;
    private String username;
    private String temporaryPassword;
    private LocalDateTime temporaryPasswordExpiresAt;

    public CandidateCredentialsResponse() {
    }

    public CandidateCredentialsResponse(Long learnerId, String name, String cohort, String username,
                                        String temporaryPassword, LocalDateTime temporaryPasswordExpiresAt) {
        this.learnerId = learnerId;
        this.name = name;
        this.cohort = cohort;
        this.username = username;
        this.temporaryPassword = temporaryPassword;
        this.temporaryPasswordExpiresAt = temporaryPasswordExpiresAt;
    }

    public Long getLearnerId() { return learnerId; }
    public void setLearnerId(Long learnerId) { this.learnerId = learnerId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCohort() { return cohort; }
    public void setCohort(String cohort) { this.cohort = cohort; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getTemporaryPassword() { return temporaryPassword; }
    public void setTemporaryPassword(String temporaryPassword) { this.temporaryPassword = temporaryPassword; }
    public LocalDateTime getTemporaryPasswordExpiresAt() { return temporaryPasswordExpiresAt; }
    public void setTemporaryPasswordExpiresAt(LocalDateTime t) { this.temporaryPasswordExpiresAt = t; }
}