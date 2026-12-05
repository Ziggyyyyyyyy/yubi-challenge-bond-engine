package com.yubi.bondengine;

import java.time.LocalDate;
import java.util.List;

public record PricingResult(
        String isin,
        LocalDate settlementDate,
        double cleanPrice,
        double dirtyPrice,
        double accruedInterest,
        double ytm,
        double macaulayDuration,
        double modifiedDuration,
        double convexity,
        double priceElasticityOfDemand,
        double marginalDemandShiftPct,
        List<CashFlow> cashFlows
) {}
