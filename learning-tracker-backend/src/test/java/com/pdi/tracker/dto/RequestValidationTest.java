package com.pdi.tracker.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static boolean failsOn(Set<? extends ConstraintViolation<?>> violations, String field) {
        return violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals(field));
    }

    private static ActivityRequest activity(String title, String topic, Double hours) {
        ActivityRequest request = new ActivityRequest();
        request.setTitle(title);
        request.setTopic(topic);
        request.setPlannedHours(hours);
        return request;
    }

    private static CreateCandidateRequest candidate(String name, String email, String cohort) {
        CreateCandidateRequest request = new CreateCandidateRequest();
        request.setName(name);
        request.setEmail(email);
        request.setCohort(cohort);
        return request;
    }

    private static ChangePasswordRequest password(String current, String next) {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword(current);
        request.setNewPassword(next);
        return request;
    }

    // ── Activity ──────────────────────────────────────
    @Test
    void activity_valid_hasNoViolations() {
        assertTrue(validator.validate(activity("React Basics", "Frontend", 6.0)).isEmpty());
    }

    @Test
    void activity_requiresTitleTopicAndHours() {
        assertTrue(failsOn(validator.validate(activity("", "Frontend", 6.0)), "title"));
        assertTrue(failsOn(validator.validate(activity("   ", "Frontend", 6.0)), "title"));
        assertTrue(failsOn(validator.validate(activity("React", "", 6.0)), "topic"));
        assertTrue(failsOn(validator.validate(activity("React", "Frontend", null)), "plannedHours"));
    }

    @Test
    void activity_rejectsZeroAndNegativeHours() {
        assertTrue(failsOn(validator.validate(activity("React", "Frontend", 0.0)), "plannedHours"));
        assertTrue(failsOn(validator.validate(activity("React", "Frontend", -2.0)), "plannedHours"));
    }

    // ── Candidate ─────────────────────────────────────
    @Test
    void candidate_requiresNameEmailAndCohort() {
        assertTrue(failsOn(validator.validate(candidate("", "a@example.com", "C1")), "name"));
        assertTrue(failsOn(validator.validate(candidate("Ann", "", "C1")), "email"));
        assertTrue(failsOn(validator.validate(candidate("Ann", "a@example.com", "")), "cohort"));
    }

    @Test
    void candidate_rejectsInvalidEmail() {
        assertTrue(failsOn(validator.validate(candidate("Ann", "not-an-email", "C1")), "email"));
        assertTrue(validator.validate(candidate("Ann", "ann@example.com", "C1")).isEmpty());
    }

    // ── Password policy ───────────────────────────────
    @Test
    void newPassword_mustBeLongEnoughAndMixLettersWithNumbers() {
        assertTrue(failsOn(validator.validate(password("old", "short1")), "newPassword"));
        assertTrue(failsOn(validator.validate(password("old", "nodigitshere")), "newPassword"));
        assertTrue(failsOn(validator.validate(password("old", "12345678")), "newPassword"));
        assertTrue(validator.validate(password("old", "NewPass123")).isEmpty());
    }
}