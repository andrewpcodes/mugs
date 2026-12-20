package com.overmild.mugs.services;

import com.overmild.mugs.models.MugStats;
import com.overmild.mugs.models.entities.FillTotals;
import com.overmild.mugs.models.entities.MugEntity;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Works out what a mug has earned back. Each fill saves
 * {@code price x (size - standardPour) / standardPour}: the extra beer over a standard pour at the same price.
 * A half pour compares half the mug with half a standard pour, so the ratio is the same, and the total saved is
 * simply the total spent times that ratio.
 */
final class MugStatsCalculator {

    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private MugStatsCalculator() {
    }

    static MugStats calculate(MugEntity mug, FillTotals totals) {
        BigDecimal extraPerFullPour = mug.sizeOunces().subtract(mug.standardPourOunces());
        BigDecimal savingRatio = extraPerFullPour.divide(mug.standardPourOunces(), 10, RoundingMode.HALF_UP);

        BigDecimal saved = totals.totalSpent().multiply(savingRatio).setScale(2, RoundingMode.HALF_UP);
        BigDecimal extraOunces = extraPerFullPour.multiply(BigDecimal.valueOf(totals.fullPours()))
                .add(extraPerFullPour.multiply(BigDecimal.valueOf(totals.halfPours())).divide(TWO))
                .setScale(1, RoundingMode.HALF_UP);
        BigDecimal leftToPayoff = mug.membershipCost().subtract(saved).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        return new MugStats()
                .fillCount(totals.fillCount())
                .fullPours(totals.fullPours())
                .halfPours(totals.halfPours())
                .totalSpent(totals.totalSpent().setScale(2, RoundingMode.HALF_UP))
                .extraOunces(extraOunces)
                .saved(saved)
                .leftToPayoff(leftToPayoff)
                .paidOff(leftToPayoff.signum() == 0)
                .lastFilledOn(totals.lastFilledOn());
    }
}
