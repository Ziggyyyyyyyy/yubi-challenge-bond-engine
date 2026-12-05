package com.yubi.bondengine;

import java.time.LocalDate;
import java.util.Objects;

public record BondTermSheet(
        String isin,
        double faceValue,
        double couponRate,
        LocalDate issueDate,
        LocalDate maturityDate,
        Frequency frequency,
        DayCountConvention dayCount,
        double demandElasticityCoeff
) {
    public BondTermSheet {
        Objects.requireNonNull(isin, "ISIN cannot be null");
        Objects.requireNonNull(issueDate, "Issue date cannot be null");
        Objects.requireNonNull(maturityDate, "Maturity date cannot be null");
        Objects.requireNonNull(frequency, "Frequency cannot be null");
        Objects.requireNonNull(dayCount, "Day count convention cannot be null");

        if (faceValue <= 0.0) {
            throw new IllegalArgumentException("Face value must be strictly positive.");
        }
        if (couponRate < 0.0) {
            throw new IllegalArgumentException("Coupon rate cannot be negative.");
        }
        if (!maturityDate.isAfter(issueDate)) {
            throw new IllegalArgumentException("Maturity date must be strictly after issue date.");
        }
    }

    public BondTermSheet(
            String isin,
            double faceValue,
            double couponRate,
            LocalDate issueDate,
            LocalDate maturityDate,
            Frequency frequency,
            DayCountConvention dayCount
    ) {
        this(isin, faceValue, couponRate, issueDate, maturityDate, frequency, dayCount, -1.25);
    }
}
