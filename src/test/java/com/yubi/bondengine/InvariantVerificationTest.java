package com.yubi.bondengine;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class InvariantVerificationTest {

    @Test
    void testParBondInvariant() {
        BondTermSheet bond = new BondTermSheet(
                "IN0000000001",
                1000.0,
                0.08,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2029, 1, 1),
                Frequency.SEMI_ANNUAL,
                DayCountConvention.THIRTY_360
        );
        PricingResult res = BondPricer.priceFromYield(bond, LocalDate.of(2025, 1, 1), 0.08);
        assertEquals(0.0, res.accruedInterest(), 1e-12);
        assertEquals(1000.0, res.cleanPrice(), 1e-10);
        assertEquals(1000.0, res.dirtyPrice(), 1e-10);
    }

    @Test
    void testPriceYtmRoundtripParityAcrossAllConventions() {
        for (DayCountConvention conv : DayCountConvention.values()) {
            BondTermSheet bond = new BondTermSheet(
                    "IN-" + conv.name(),
                    100.0,
                    0.065,
                    LocalDate.of(2023, 3, 15),
                    LocalDate.of(2030, 3, 15),
                    Frequency.QUARTERLY,
                    conv
            );
            LocalDate settlement = LocalDate.of(2025, 5, 2);
            PricingResult firstPass = BondPricer.priceFromYield(bond, settlement, 0.08125);
            PricingResult secondPass = BondPricer.priceFromCleanMarketPrice(
                    bond, settlement, firstPass.cleanPrice()
            );

            assertEquals(0.08125, secondPass.ytm(), 1e-10);
            assertEquals(firstPass.dirtyPrice(), secondPass.dirtyPrice(), 1e-10);
        }
    }

    @Test
    void testTaylorSecondOrderConvexityBound() {
        BondTermSheet bond = new BondTermSheet(
                "IN0000000003",
                1000.0,
                0.07,
                LocalDate.of(2022, 6, 1),
                LocalDate.of(2032, 6, 1),
                Frequency.SEMI_ANNUAL,
                DayCountConvention.ACT_365F
        );
        LocalDate settlement = LocalDate.of(2025, 8, 10);
        PricingResult base = BondPricer.priceFromYield(bond, settlement, 0.07);
        double dy = 0.01;
        PricingResult shocked = BondPricer.priceFromYield(bond, settlement, 0.07 + dy);

        double predictedDp = base.dirtyPrice() * (
                -base.modifiedDuration() * dy + 0.5 * base.convexity() * dy * dy
        );
        double actualDp = shocked.dirtyPrice() - base.dirtyPrice();

        assertEquals(actualDp, predictedDp, Math.abs(actualDp) * 1e-3);
    }

    @Test
    void testLeapYearActActBoundary() {
        double yf = DayCountCalculator.yearFraction(
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2025, 1, 1),
                DayCountConvention.ACT_ACT
        );
        assertEquals(1.0, yf, 1e-12);
    }

    @Test
    void testZeroCouponBondMacaulayDuration() {
        BondTermSheet bond = new BondTermSheet(
                "IN0000000004",
                1000.0,
                0.0,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2030, 1, 1),
                Frequency.ANNUAL,
                DayCountConvention.ACT_365F
        );
        LocalDate settlement = LocalDate.of(2025, 1, 1);
        PricingResult res = BondPricer.priceFromYield(bond, settlement, 0.06);
        double expectedTtm = 1826.0 / 365.0;

        assertEquals(expectedTtm, res.macaulayDuration(), 1e-10);
    }
}
