package com.yubi.bondengine;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ScheduleGenerator {

    public record ScheduleOutput(double accruedInterest, List<CashFlow> futureFlows) {}

    private ScheduleGenerator() {}

    public static ScheduleOutput generate(BondTermSheet bond, LocalDate settlementDate) {
        if (!settlementDate.isBefore(bond.maturityDate())) {
            throw new IllegalArgumentException("Settlement date must be strictly before maturity date.");
        }
        if (settlementDate.isBefore(bond.issueDate())) {
            throw new IllegalArgumentException("Settlement date cannot precede issue date.");
        }

        int stepMonths = 12 / bond.frequency().getPaymentsPerYear();
        List<LocalDate> dates = new ArrayList<>();
        LocalDate current = bond.maturityDate();
        int k = 0;

        // Backward-anchored coupon schedule generation preserving end-of-month alignment
        while (current.isAfter(bond.issueDate())) {
            dates.add(current);
            k++;
            current = bond.maturityDate().minusMonths((long) k * stepMonths);
        }
        dates.add(bond.issueDate());
        Collections.reverse(dates);

        double accruedInterest = 0.0;
        List<CashFlow> futureFlows = new ArrayList<>();

        for (int i = 1; i < dates.size(); i++) {
            LocalDate periodStart = dates.get(i - 1);
            LocalDate periodEnd = dates.get(i);

            if (!periodEnd.isAfter(settlementDate)) {
                continue;
            }

            double periodYf = DayCountCalculator.yearFraction(periodStart, periodEnd, bond.dayCount());
            double couponPmt = bond.faceValue() * bond.couponRate() * periodYf;

            if (periodStart.isBefore(settlementDate) && settlementDate.isBefore(periodEnd)) {
                double accruedYf = DayCountCalculator.yearFraction(periodStart, settlementDate, bond.dayCount());
                accruedInterest = bond.faceValue() * bond.couponRate() * accruedYf;
            }

            double timeToPmt = DayCountCalculator.yearFraction(settlementDate, periodEnd, bond.dayCount());
            double principal = periodEnd.isEqual(bond.maturityDate()) ? bond.faceValue() : 0.0;

            futureFlows.add(new CashFlow(
                    periodEnd,
                    timeToPmt,
                    periodYf,
                    couponPmt,
                    principal
            ));
        }

        return new ScheduleOutput(accruedInterest, Collections.unmodifiableList(futureFlows));
    }
}
