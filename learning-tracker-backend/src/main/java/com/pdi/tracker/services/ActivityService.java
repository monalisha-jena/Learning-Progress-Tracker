package com.pdi.tracker.services;

import com.pdi.tracker.dto.ActivityRequest;
import com.pdi.tracker.dto.ActivityResponse;
import com.pdi.tracker.exception.ResourceNotFoundException;
import com.pdi.tracker.models.Activity;
import com.pdi.tracker.repositories.ActivityRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ActivityService {

    @Autowired
    private ActivityRepository activityRepository;

    // ── Create Activity ───────────────────────────────
    public ActivityResponse createActivity(ActivityRequest request) {

        Activity activity = new Activity();
        activity.setTitle(request.getTitle().trim());
        activity.setTopic(request.getTopic().trim());
        activity.setPlannedHours(request.getPlannedHours());

        activityRepository.save(activity);

        return mapToActivityResponse(activity);
    }

    // ── Get All Activities ────────────────────────────
    public List<ActivityResponse> getAllActivities() {

        List<Activity> activities = activityRepository.findAll();
        List<ActivityResponse> responses = new ArrayList<>();

        for (Activity activity : activities) {
            responses.add(mapToActivityResponse(activity));
        }

        return responses;
    }

    // ── Update Activity ───────────────────────────────
    public ActivityResponse updateActivity(Long id, ActivityRequest request) {

        Activity existing = activityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found with ID " + id));

        existing.setTitle(request.getTitle().trim());
        existing.setTopic(request.getTopic().trim());
        existing.setPlannedHours(request.getPlannedHours());

        activityRepository.save(existing);

        return mapToActivityResponse(existing);
    }

    // ── Private Helper ────────────────────────────────
    private ActivityResponse mapToActivityResponse(Activity activity) {
        return new ActivityResponse(
                activity.getId(),
                activity.getTitle(),
                activity.getTopic(),
                activity.getPlannedHours()
        );
    }
}