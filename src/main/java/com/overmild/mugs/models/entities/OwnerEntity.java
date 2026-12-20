package com.overmild.mugs.models.entities;

import java.time.Instant;
import java.util.UUID;

public record OwnerEntity(
        UUID id,
        String displayName,
        String email,
        String avatarUrl,
        String homeVenue,
        Instant createdAt,
        Instant updatedAt
) {
}
