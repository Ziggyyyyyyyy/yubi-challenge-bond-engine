package com.yubi.bondengine;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public final class Main {

    public static void main(String[] args) {
        int numBonds = 100_000;
        System.out.println("=== Yubi High-Precision Bond Pricing Engine (Java 17) ===");
        System.out.printf("Generating %,d heterogeneous fixed-income instruments...%n", numBonds);

        DayCountConvention[] conventions = DayCountConvention.values();
        Frequency[] frequencies = Frequency.values();
        Random rng = new Random(42L);

        List<BondTermSheet> bonds = new ArrayList<>(numBonds);
        LocalDate settlement = LocalDate.of(2025, 6, 15);

        for (int i = 0; i < numBonds; i++) {
            LocalDate issue = settlement.minusDays(1 + rng.nextInt(1500));
            LocalDate maturity = settlement.plusDays(365L * (1 + rng.nextInt(20)));
            double coupon = Math.round((0.04 + rng.nextDouble() * 0.07) * 10000.0) / 10000.0;
            double elasticity = Math.round((-2.5 + rng.nextDouble() * 2.0) * 100.0) / 100.0;

            bonds.add(new BondTermSheet(
                    String.format("IN002026%06d", i),
                    1000.0,
                    coupon,
                    issue,
                    maturity,
                    frequencies[rng.nextInt(frequencies.length)],
                    conventions[rng.nextInt(conventions.length)],
                    elasticity
            ));
        }

        // JVM JIT warmup pass
        for (int i = 0; i < 5_000; i++) {
            BondPricer.priceFromYield(bonds.get(i), settlement, 0.0725);
        }

        double[] latenciesUs = new double[numBonds];
        long t0 = System.nanoTime();

        for (int i = 0; i < numBonds; i++) {
            BondTermSheet b = bonds.get(i);
            long startOp = System.nanoTime();
            if ((i & 1) == 0) {
                BondPricer.priceFromYield(b, settlement, 0.0725);
            } else {
                BondPricer.priceFromCleanMarketPrice(b, settlement, 985.50);
            }
            latenciesUs[i] = (System.nanoTime() - startOp) / 1_000.0;
        }

        double totalElapsedSec = (System.nanoTime() - t0) / 1_000_000_000.0;
        Arrays.sort(latenciesUs);

        double p50 = latenciesUs[(int) (0.50 * numBonds)];
        double p95 = latenciesUs[(int) (0.95 * numBonds)];
        double p99 = latenciesUs[(int) (0.99 * numBonds)];
        double throughput = numBonds / totalElapsedSec;

        System.out.printf("Completed %,d valuations in %.3fs (%,.0f bonds/sec)%n",
                numBonds, totalElapsedSec, throughput);
        System.out.printf("Latency Percentiles -> P50: %.2f us | P95: %.2f us | P99: %.2f us%n",
                p50, p95, p99);
    }
}
