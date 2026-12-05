package com.yubi.bondengine;

import java.time.LocalDate;
import java.util.List;

public final class BondPricer {

    private static final double RELATIVE_TOLERANCE = 1e-11;
    private static final int MAX_ITERATIONS = 200;

    private BondPricer() {}

    private record PvDerivatives(double dirtyPrice, double dpDy, double d2pDy2) {}

    private static PvDerivatives evaluatePvAndDerivatives(
            double[] amounts, double[] times, double ytm, int freq
    ) {
        double ratePerPeriod = ytm / freq;
        double base = 1.0 + ratePerPeriod;
        double invFreq = 1.0 / freq;

        double dirtyPrice = 0.0;
        double dpDy = 0.0;
        double d2pDy2 = 0.0;

        for (int i = 0; i < amounts.length; i++) {
            double t = times[i];
            double cf = amounts[i];
            double periods = t * freq;

            double df = Math.pow(base, -periods);
            double df1 = df / base;
            double df2 = df1 / base;

            dirtyPrice += cf * df;
            dpDy += -t * cf * df1;
            d2pDy2 += t * (t + invFreq) * cf * df2;
        }

        return new PvDerivatives(dirtyPrice, dpDy, d2pDy2);
    }

    public static double solveYtm(
            double[] amounts,
            double[] times,
            double targetDirtyPrice,
            int freq
    ) {
        if (targetDirtyPrice <= 0.0) {
            throw new IllegalArgumentException("Target dirty price must be strictly positive.");
        }

        double low = -freq + 1e-9;
        double high = 5.0;
        double tol = RELATIVE_TOLERANCE * Math.max(1.0, targetDirtyPrice);

        // Dynamically expand lower bracket if target price exceeds PV at low
        while (evaluatePvAndDerivatives(amounts, times, low, freq).dirtyPrice() < targetDirtyPrice) {
            high = low;
            low = -freq + (low + freq) * 0.1;
            if (low <= -freq) {
                throw new IllegalArgumentException("Target dirty price implies yield <= -100% per period.");
            }
        }

        // Dynamically expand upper bracket for short-dated deeply discounted bonds
        while (evaluatePvAndDerivatives(amounts, times, high, freq).dirtyPrice() > targetDirtyPrice) {
            low = high;
            high *= 2.0;
            if (high > 1e9) {
                throw new IllegalArgumentException("Target dirty price implies unbounded yield.");
            }
        }

        double y = (low < 0.05 && 0.05 < high) ? 0.05 : 0.5 * (low + high);

        for (int iter = 0; iter < MAX_ITERATIONS; iter++) {
            PvDerivatives eval = evaluatePvAndDerivatives(amounts, times, y, freq);
            double diff = eval.dirtyPrice() - targetDirtyPrice;

            if (Math.abs(diff) <= tol || (high - low) <= 1e-14 * Math.max(1.0, Math.abs(y))) {
                return y;
            }

            if (diff > 0.0) {
                low = Math.max(low, y);
            } else {
                high = Math.min(high, y);
            }

            if (Math.abs(eval.dpDy()) > 1e-18) {
                double yNext = y - (diff / eval.dpDy());
                if (yNext > low && yNext < high) {
                    y = yNext;
                    continue;
                }
            }

            y = 0.5 * (low + high);
        }

        throw new IllegalStateException("YTM solver failed to converge within " + MAX_ITERATIONS + " iterations.");
    }

    public static PricingResult priceFromYield(
            BondTermSheet bond,
            LocalDate settlementDate,
            double ytm
    ) {
        return computePricing(bond, settlementDate, ytm, null, 10.0);
    }

    public static PricingResult priceFromCleanMarketPrice(
            BondTermSheet bond,
            LocalDate settlementDate,
            double marketCleanPrice
    ) {
        return computePricing(bond, settlementDate, null, marketCleanPrice, 10.0);
    }

    public static PricingResult computePricing(
            BondTermSheet bond,
            LocalDate settlementDate,
            Double ytmInput,
            Double marketCleanPriceInput,
            double yieldShockBps
    ) {
        if ((ytmInput == null) == (marketCleanPriceInput == null)) {
            throw new IllegalArgumentException("Provide exactly one of ytmInput or marketCleanPriceInput.");
        }

        ScheduleGenerator.ScheduleOutput schedule = ScheduleGenerator.generate(bond, settlementDate);
        double accrued = schedule.accruedInterest();
        List<CashFlow> flows = schedule.futureFlows();

        int n = flows.size();
        double[] amounts = new double[n];
        double[] times = new double[n];
        for (int i = 0; i < n; i++) {
            CashFlow cf = flows.get(i);
            amounts[i] = cf.totalAmount();
            times[i] = cf.yearFractionFromSettlement();
        }

        int freq = bond.frequency().getPaymentsPerYear();
        double ytm = (ytmInput != null)
                ? ytmInput
                : solveYtm(amounts, times, marketCleanPriceInput + accrued, freq);

        PvDerivatives eval = evaluatePvAndDerivatives(amounts, times, ytm, freq);
        double dirtyPrice = eval.dirtyPrice();
        double cleanPrice = dirtyPrice - accrued;

        double modifiedDuration = -eval.dpDy() / dirtyPrice;
        double macaulayDuration = modifiedDuration * (1.0 + ytm / freq);
        double convexity = eval.d2pDy2() / dirtyPrice;

        double dy = yieldShockBps / 10_000.0;
        double pctPriceChange = (-modifiedDuration * dy) + (0.5 * convexity * dy * dy);
        double marginalDemandShiftPct = bond.demandElasticityCoeff() * pctPriceChange * 100.0;

        return new PricingResult(
                bond.isin(),
                settlementDate,
                cleanPrice,
                dirtyPrice,
                accrued,
                ytm,
                macaulayDuration,
                modifiedDuration,
                convexity,
                bond.demandElasticityCoeff(),
                marginalDemandShiftPct,
                flows
        );
    }
}
