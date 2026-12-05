package com.yubi.bondengine;

import java.time.LocalDate;

public record CashFlow(
        LocalDate paymentDate,
        double yearFractionFromSettlement,
        double accrualFactor,
        double couponAmount,
        double principalAmount
) {
    public double totalAmount() {
        return couponAmount + principalAmount;
    }
}
