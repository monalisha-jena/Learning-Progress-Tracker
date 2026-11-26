package com.pdi.tracker.dto;

public class LoginResponse {

    private String role;
    private boolean mustChangePassword;
    private String email;

    public LoginResponse() {
    }

    public LoginResponse(String role, boolean mustChangePassword, String email) {
        this.role = role;
        this.mustChangePassword = mustChangePassword;
        this.email = email;
    }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}