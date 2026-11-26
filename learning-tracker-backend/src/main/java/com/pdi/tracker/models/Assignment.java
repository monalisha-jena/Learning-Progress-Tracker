package com.pdi.tracker.models;

import jakarta.persistence.*;

@Entity
@Table(name = "assignments",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_learner_activity",
                columnNames = {"learner_id", "activity_id"}))
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "learner_id", nullable = false)
    private Learner learner;

    @ManyToOne(optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssignmentStatus status;

    public Assignment() {
    }

    public Assignment(Learner learner, Activity activity) {
        this.learner = learner;
        this.activity = activity;
    }

    // ── Lifecycle hook ─────────────────────────────────
    @PrePersist
    protected void onCreate() {
        if (status == null) {
            status = AssignmentStatus.NOT_STARTED;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Learner getLearner() { return learner; }
    public void setLearner(Learner learner) { this.learner = learner; }
    public Activity getActivity() { return activity; }
    public void setActivity(Activity activity) { this.activity = activity; }
    public AssignmentStatus getStatus() { return status; }
    public void setStatus(AssignmentStatus status) { this.status = status; }

    @Override
    public String toString() {
        return "Assignment [id=" + id + ", status=" + status + "]";
    }
}