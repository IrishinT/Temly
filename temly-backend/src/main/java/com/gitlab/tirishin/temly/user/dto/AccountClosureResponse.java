package com.gitlab.tirishin.temly.user.dto;

import java.time.Instant;

public record AccountClosureResponse(Instant deletionDeadline) {}
