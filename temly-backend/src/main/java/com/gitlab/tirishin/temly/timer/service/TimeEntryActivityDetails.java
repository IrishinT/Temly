package com.gitlab.tirishin.temly.timer.service;

import com.gitlab.tirishin.temly.projects.entity.ProjectEntity;
import com.gitlab.tirishin.temly.timer.entity.TimeEntryEntity;

import java.util.HashMap;
import java.util.Map;

final class TimeEntryActivityDetails {

    private TimeEntryActivityDetails() {}

    static Map<String, Object> snapshot(TimeEntryEntity entry) {
        Map<String, Object> details = new HashMap<>();
        details.put("startTime", entry.getStartTime().toString());
        String description = entry.getDescription();
        if (description != null && !description.isBlank()) {
            details.put("description", description);
        }
        ProjectEntity project = entry.getProject();
        if (project != null) {
            details.put("projectName", project.getName());
        }
        return details;
    }
}
