package com.gitlab.tirishin.temly.timer.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record TimeEntryChanges(
        TimeEntryFieldChange description,
        TimeEntryFieldChange projectId,
        TimeEntryFieldChange startTime,
        TimeEntryFieldChange endTime,
        TimeEntryFieldChange duration,
        TimeEntryFieldChange tagIds
) {}
