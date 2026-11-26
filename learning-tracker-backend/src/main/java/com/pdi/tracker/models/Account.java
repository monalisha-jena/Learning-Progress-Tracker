package com.pdi.tracker.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Stored trimmed + lowercase (see EmailNormalizer) ─
    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    @Column(name = "temp_password_expiry")
    private LocalDateTime tempPasswordExpiry;

    public Account() {
    }

    public Account(String email, String passwordHash, Role role,
                   boolean mustChangePassword, LocalDateTime tempPasswordExpiry) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
        this.tempPasswordExpiry = tempPasswordExpiry;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }
    public LocalDateTime getTempPasswordExpiry() { return tempPasswordExpiry; }
    public void setTempPasswordExpiry(LocalDateTime tempPasswordExpiry) { this.tempPasswordExpiry = tempPasswordExpiry; }

    // ── toString (never includes the password hash) ────
    @Override
    public String toString() {
        return "Account [id=" + id + ", email=" + email + ", role=" + role + "]";
    }
}