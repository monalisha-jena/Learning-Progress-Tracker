package com.pdi.tracker.dto;

public class CohortSummaryResponse {

    private long totalLearners;
    private long totalAssignments;
    private long completedAssignments;
    private long inProgressAssignments;
    private long notStartedAssignments;

    public CohortSummaryResponse() {
    }

    public CohortSummaryResponse(long totalLearners, long totalAssignments, long completedAssignments,
                                 long inProgressAssignments, long notStartedAssignments) {
        this.totalLearners = totalLearners;
        this.totalAssignments = totalAssignments;
        this.completedAssignments = completedAssignments;
        this.inProgressAssignments = inProgressAssignments;
        this.notStartedAssignments = notStartedAssignments;
    }

    public long getTotalLearners() { return totalLearners; }
    public void setTotalLearners(long totalLearners) { this.totalLearners = totalLearners; }
    public long getTotalAssignments() { return totalAssignments; }
    public void setTotalAssignments(long totalAssignments) { this.totalAssignments = totalAssignments; }
    public long getCompletedAssignments() { return completedAssignments; }
    public void setCompletedAssignments(long completedAssignments) { this.completedAssignments = completedAssignments; }
    public long getInProgressAssignments() { return inProgressAssignments; }
    public void setInProgressAssignments(long inProgressAssignments) { this.inProgressAssignments = inProgressAssignments; }
    public long getNotStartedAssignments() { return notStartedAssignments; }
    public void setNotStartedAssignments(long notStartedAssignments) { this.notStartedAssignments = notStartedAssignments; }
}