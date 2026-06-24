package com.nexus.identity.event;

import java.time.Instant;

public record UserLoggedInEvent(
        String eventId,
        String userId,
        String email,
        Instant occurredAt
) {
}