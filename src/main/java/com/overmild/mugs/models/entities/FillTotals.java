package com.overmild.mugs.models.entities;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Aggregates over one mug's fills, read in a single query. */
public record FillTotals(
        int fullPours,
        int halfPours,
        BigDecimal totalSpent,
        LocalDate lastFilledOn
) {
    public static final FillTotals NONE = new FillTotals(0, 0, BigDecimal.ZERO, null);

    public int fillCount() {
        return fullPours + halfPours;
    }
}
