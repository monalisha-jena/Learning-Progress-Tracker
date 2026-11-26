package com.pdi.tracker.config;

import com.pdi.tracker.models.*;
import com.pdi.tracker.repositories.*;
import com.pdi.tracker.util.EmailNormalizer;
import com.pdi.tracker.util.PasswordGenerator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private LearnerRepository learnerRepository;

    @Autowired
    private ActivityRepository activityRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.coordinator.email}")
    private String coordinatorEmail;

    @Value("${app.coordinator.password}")
    private String coordinatorPassword;

    @Override
    public void run(String... args) {
        seedCoordinator();

        if (activityRepository.count() == 0 && learnerRepository.count() == 0) {
            seedDemoData();
        }
    }

    // ── Initial coordinator (from configuration) ──────
    private void seedCoordinator() {
        String email = EmailNormalizer.normalize(coordinatorEmail);

        if (email == null || email.isBlank() || coordinatorPassword == null || coordinatorPassword.length() < 8) {
            throw new IllegalStateException(
                    "Set app.coordinator.email and an app.coordinator.password of at least 8 characters");
        }

        if (!accountRepository.existsByEmail(email)) {
            accountRepository.save(new Account(email, passwordEncoder.encode(coordinatorPassword),
                    Role.COORDINATOR, false, null));
            System.out.println("[DataSeeder] Initial coordinator created: " + email);
        }
    }

    // ── Demo activities, learners (locked) and assignments ─
    private void seedDemoData() {

        Object[][] activityData = {
                {"Java Fundamentals", "Backend", 6.0},
                {"Spring Boot REST APIs", "Backend", 8.0},
                {"SQL and Database Design", "Database", 5.0},
                {"Angular Basics", "Frontend", 6.0},
                {"Git and Version Control", "Tools", 3.0},
                {"Testing with JUnit and Mockito", "Quality", 4.0},
                {"Web Security Essentials", "Security", 4.0},
                {"Agile and Scrum", "Process", 2.5}
        };

        List<Activity> activities = new ArrayList<>();
        for (Object[] row : activityData) {
            activities.add(activityRepository.save(new Activity((String) row[0], (String) row[1], (Double) row[2])));
        }

        String[][] people = {
                {"Aarav Sharma", "aarav.sharma@example.com", "Cohort 1"},
                {"Priya Nair", "priya.nair@example.com", "Cohort 1"},
                {"Rohan Mehta", "rohan.mehta@example.com", "Cohort 1"},
                {"Sneha Iyer", "sneha.iyer@example.com", "Cohort 2"},
                {"Kabir Singh", "kabir.singh@example.com", "Cohort 2"},
                {"Ananya Das", "ananya.das@example.com", "Cohort 2"}
        };

        List<Learner> learners = new ArrayList<>();
        for (String[] person : people) {
            // ── Locked account: unknown random password, already expired.
            //    The coordinator uses "reset password" to issue real credentials.
            Account account = accountRepository.save(new Account(
                    person[1],
                    passwordEncoder.encode(PasswordGenerator.generate()),
                    Role.CANDIDATE, true, LocalDateTime.now().minusMinutes(1)));
            learners.add(learnerRepository.save(new Learner(person[0], person[2], account)));
        }

        AssignmentStatus[] statuses = AssignmentStatus.values();
        for (int i = 0; i < learners.size(); i++) {
            for (int j = 0; j < 3; j++) {
                Assignment assignment = new Assignment(learners.get(i), activities.get((i + j) % activities.size()));
                assignment.setStatus(statuses[(i + j) % statuses.length]);
                assignmentRepository.save(assignment);
            }
        }

        System.out.println("[DataSeeder] Demo data created. Use 'reset password' as coordinator to log in as a seeded learner.");
    }
}