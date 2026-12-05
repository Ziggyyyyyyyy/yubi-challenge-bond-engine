# Yubi Engineering Challenge: High-Precision Bond Pricing Engine (Java 17)

Deterministic, zero-allocation hot-path fixed-income valuation engine built on Java 17 and JUnit 5. Supports ISDA day-count conventions (`30/360`, `ACT/360`, `ACT/365F`, `ACT/ACT`), backward-anchored coupon scheduling, hybrid Newton-Raphson/Bisection YTM inversion, analytical Duration/Convexity, and Price Elasticity of Demand sensitivity modeling.

## One-Command Execution

Run the full JUnit 5 invariant test suite and 100,000-bond throughput benchmark end-to-end:

git clone https://github.com/Ziggyyyyyyyy/yubi-challenge-bond-engine.git
cd yubi-challenge-bond-engine
```bash
mvn clean test exec:java
