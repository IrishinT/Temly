package com.gitlab.tirishin.temly.timer.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record TimeEntryFieldChange(Object oldValue, Object newValue) {}
