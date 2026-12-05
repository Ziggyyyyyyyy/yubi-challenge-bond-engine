package com.yubi.bondengine;

import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;

public final class DayCountCalculator {

    private DayCountCalculator() {}

    public static double yearFraction(LocalDate start, LocalDate end, DayCountConvention convention) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("End date " + end + " precedes start date " + start);
        }
        if (end.isEqual(start)) {
            return 0.0;
        }

        long actualDays = ChronoUnit.DAYS.between(start, end);

        return switch (convention) {
            case THIRTY_360 -> {
                int d1 = Math.min(start.getDayOfMonth(), 30);
                int d2 = (end.getDayOfMonth() == 31 && d1 == 30) ? 30 : end.getDayOfMonth();
                long days = 360L * (end.getYear() - start.getYear())
                        + 30L * (end.getMonthValue() - start.getMonthValue())
                        + (d2 - d1);
                yield days / 360.0;
            }
            case ACT_360 -> actualDays / 360.0;
            case ACT_365F -> actualDays / 365.0;
            case ACT_ACT -> computeActActIsda(start, end, actualDays);
        };
    }

    private static double computeActActIsda(LocalDate start, LocalDate end, long actualDays) {
        if (start.getYear() == end.getYear()) {
            double denom = Year.isLeap(start.getYear()) ? 366.0 : 365.0;
            return actualDays / denom;
        }

        LocalDate endOfStartYear = LocalDate.of(start.getYear(), 12, 31);
        LocalDate startOfEndYear = LocalDate.of(end.getYear(), 1, 1);

        long daysFirst = ChronoUnit.DAYS.between(start, endOfStartYear) + 1;
        double denomFirst = Year.isLeap(start.getYear()) ? 366.0 : 365.0;

        long daysLast = ChronoUnit.DAYS.between(startOfEndYear, end);
        double denomLast = Year.isLeap(end.getYear()) ? 366.0 : 365.0;

        int fullYears = Math.max(0, end.getYear() - start.getYear() - 1);
        return (daysFirst / denomFirst) + fullYears + (daysLast / denomLast);
    }
}
