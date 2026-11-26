package com.pdi.tracker.repositories;

import com.pdi.tracker.models.Assignment;
import com.pdi.tracker.models.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    List<Assignment> findByLearnerId(Long learnerId);

    boolean existsByLearnerIdAndActivityId(Long learnerId, Long activityId);

    long countByStatus(AssignmentStatus status);

}