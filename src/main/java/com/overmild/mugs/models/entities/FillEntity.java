package com.overmild.mugs.models.entities;

import com.overmild.mugs.models.Pour;
import com.overmild.mugs.models.Style;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record FillEntity(
        Long id,
        Long mugId,
        UUID ownerId,
        Pour pour,
        String drinkName,
        Style style,
        BigDecimal price,
        LocalDate filledOn,
        String note,
        Instant createdAt
) {
}
