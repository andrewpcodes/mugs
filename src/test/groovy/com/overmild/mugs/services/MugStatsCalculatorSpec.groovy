package com.overmild.mugs.services

import com.overmild.mugs.models.entities.FillTotals
import com.overmild.mugs.models.entities.MugEntity
import spock.lang.Specification

import java.time.LocalDate

class MugStatsCalculatorSpec extends Specification {

    private static MugEntity mug(String size, String standard, String cost) {
        new MugEntity(1L, UUID.randomUUID(), "42", "Overmild Brewing",
                new BigDecimal(size), new BigDecimal(standard), new BigDecimal(cost),
                LocalDate.parse("2026-01-15"), LocalDate.parse("2027-01-15"), null, null)
    }

    def "a mug with no fills has saved nothing and owes its whole cost"() {
        when:
        def stats = MugStatsCalculator.calculate(mug("20", "16", "75.00"), FillTotals.NONE)

        then:
        stats.fillCount == 0
        stats.totalSpent == 0.00
        stats.saved == 0.00
        stats.extraOunces == 0.0
        stats.leftToPayoff == 75.00
        !stats.paidOff
        stats.lastFilledOn == null
    }

    def "each fill saves the price times the extra share over a standard pour"() {
        given: "11 full and 3 half pours costing 98.50 in a 20 oz mug against a 16 oz pour"
        def totals = new FillTotals(11, 3, new BigDecimal("98.50"), LocalDate.parse("2026-12-18"))

        when:
        def stats = MugStatsCalculator.calculate(mug("20", "16", "75.00"), totals)

        then:
        stats.fillCount == 14
        stats.fullPours == 11
        stats.halfPours == 3
        stats.totalSpent == 98.50
        stats.extraOunces == 50.0
        stats.saved == 24.63
        stats.leftToPayoff == 50.37
        !stats.paidOff
        stats.lastFilledOn == LocalDate.parse("2026-12-18")
    }

    def "left to payoff stops at zero once savings pass the membership cost"() {
        when:
        def stats = MugStatsCalculator.calculate(mug("32", "16", "40.00"),
                new FillTotals(10, 0, new BigDecimal("60.00"), LocalDate.parse("2026-12-18")))

        then:
        stats.saved == 60.00
        stats.leftToPayoff == 0.00
        stats.paidOff
    }

    def "a mug the same size as a standard pour saves nothing"() {
        when:
        def stats = MugStatsCalculator.calculate(mug("16", "16", "10.00"),
                new FillTotals(3, 1, new BigDecimal("20.00"), LocalDate.parse("2026-12-18")))

        then:
        stats.saved == 0.00
        stats.extraOunces == 0.0
        stats.leftToPayoff == 10.00
    }

    def "a free membership is paid off from the start"() {
        expect:
        MugStatsCalculator.calculate(mug("20", "16", "0"), FillTotals.NONE).paidOff
    }
}
