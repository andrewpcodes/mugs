package com.overmild.mugs.models.entities;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record MugEntity(
        Long id,
        UUID ownerId,
        String mugNumber,
        String venue,
        BigDecimal sizeOunces,
        BigDecimal standardPourOunces,
        BigDecimal membershipCost,
        LocalDate purchaseDate,
        LocalDate renewalDate,
        Instant createdAt,
        Instant updatedAt
) {
}
