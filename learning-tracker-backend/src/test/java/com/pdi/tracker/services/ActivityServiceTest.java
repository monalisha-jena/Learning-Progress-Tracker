package com.pdi.tracker.services;

import com.pdi.tracker.dto.ActivityRequest;
import com.pdi.tracker.dto.ActivityResponse;
import com.pdi.tracker.exception.ResourceNotFoundException;
import com.pdi.tracker.models.Activity;
import com.pdi.tracker.repositories.ActivityRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock private ActivityRepository activityRepository;

    @InjectMocks private ActivityService activityService;

    private ActivityRequest request(String title, String topic, Double hours) {
        ActivityRequest request = new ActivityRequest();
        request.setTitle(title);
        request.setTopic(topic);
        request.setPlannedHours(hours);
        return request;
    }

    @Test
    void createActivity_trimsTextAndSaves() {
        ActivityResponse response = activityService.createActivity(request("  Java Basics ", " Backend ", 6.0));

        ArgumentCaptor<Activity> captor = ArgumentCaptor.forClass(Activity.class);
        verify(activityRepository).save(captor.capture());

        assertEquals("Java Basics", captor.getValue().getTitle());
        assertEquals("Backend", captor.getValue().getTopic());
        assertEquals(6.0, captor.getValue().getPlannedHours());
        assertEquals("Java Basics", response.getTitle());
    }

    @Test
    void updateActivity_unknownId_throwsNotFound() {
        when(activityRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> activityService.updateActivity(99L, request("A", "B", 1.0)));
    }

    @Test
    void updateActivity_changesFields() {
        Activity existing = new Activity("Old", "Old topic", 1.0);
        existing.setId(3L);
        when(activityRepository.findById(3L)).thenReturn(Optional.of(existing));

        ActivityResponse response = activityService.updateActivity(3L, request("New", "New topic", 8.5));

        assertEquals("New", response.getTitle());
        assertEquals(8.5, response.getPlannedHours());
        verify(activityRepository).save(existing);
    }
}