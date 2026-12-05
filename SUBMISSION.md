**Submission Header:** Problem 1 - High-Precision Bond Pricing Engine  
**Candidate Name:** Aditi Srivastava  
**Institution & Roll Identifier:** VIT Bhopal University | 23BCE10935  
**GitHub Repository Link:** https://github.com/Ziggyyyyyyyy/yubi-challenge-bond-engine  
**Target Commit Hash:** 431cfa1a8e85a02cacac7cff754bb5329eaab55e  

## 1. Problem Definition
Institutional fixed-income platforms require deterministic, low-latency bond valuation engines capable of reconciling complex term-sheet conventions, mid-period accrued interest, non-linear yield-to-price inversions, and institutional demand sensitivity without floating-point drift or convergence failures.

## 2. Solution Approach with Usecase
A fixed-income trading desk or automated wealth platform submits an immutable `BondTermSheet` record alongside either a target Yield-to-Maturity (YTM) or observed clean market price:
1. Backward-anchored schedule generation constructs exact coupon periods from maturity to issue date, preserving end-of-month alignment.
2. Exact ISDA day-count fractions compute accrued interest and future discount horizons.
3. Primitive double-precision kernels evaluate dirty/clean prices, analytical sensitivities (Macaulay/Modified Duration, Convexity), and demand shift under yield shocks.

**Trade-off:** Chosen Java 17 with primitive `double[]` hot loops and immutable Java `record` domain types to combine enterprise type safety with JVM C2 JIT compilation speed (>125,000 bonds/sec).

## 3. User Interface Design wherever applicable
Exposed via a clean, strongly-typed programmatic API (`BondPricer.priceFromYield()` / `BondPricer.priceFromCleanMarketPrice()`) and a structured CLI benchmark runner (`com.yubi.bondengine.Main`) reporting throughput and P50/P95/P99 latency distributions.

## 4. System Architecture & Technical Approach
- **Mathematical Formulation:** Dirty price is evaluated as $P_{\text{dirty}} = \sum_{i=1}^{N} CF_i (1 + y/f)^{-f \cdot t_i}$, where $t_i$ is the exact day-count fraction from settlement. Clean price satisfies $P_{\text{clean}} = P_{\text{dirty}} - AI$.
- **Price Elasticity of Demand:** Modeled via second-order Taylor price approximation $\frac{\Delta P}{P} \approx -D_{\text{mod}}\Delta y + \frac{1}{2}C(\Delta y)^2$, yielding marginal demand shift $\%\Delta Q_d = E_d \cdot \frac{\Delta P}{P}$.
- **Data Structures & Solver:** Immutable Java `record` types prevent state mutation across threads. YTM inversion uses a safeguarded Newton-Raphson solver with dynamic bisection bracketing (`[-99%, +500%]`) to guarantee convergence even on distressed or deeply discounted bonds.

## 5. Invariants, Concurrency & Edge Conditions
- **Guaranteed Invariants:** (1) Par-bond identity ($P_{\text{clean}} \equiv \text{Face Value}$ when $\text{YTM} = \text{Coupon}$ on coupon dates), (2) Bidirectional Price-YTM roundtrip parity within $10^{-10}$, and (3) Zero-coupon Macaulay Duration equivalence to exact time-to-maturity.
- **Edge Cases Tested:** Leap-year calendar boundary splits under `ACT/ACT ISDA`, end-of-month rollovers (Feb 28/29), zero-coupon instruments, and 100 bps shock convexity bounds.
- **Concurrency:** Stateless static pure functions and immutable Java `record` models make the engine thread-safe by construction, scaling linearly across `ForkJoinPool` / `ExecutorService` workers with zero lock contention.

## 6. Empirical Benchmarks & Performance Metrics
- **Environment:** Java 17 / Maven (`pom.xml` & `maven:3.9.6-eclipse-temurin-17-alpine`), single-threaded execution after 5,000-iteration JIT warmup across 100,000 randomized heterogeneous bonds.
- **Results:** ~125,000–144,000 bonds/sec total throughput (~0.70–0.80s total runtime), P50 latency ~3.60 us, P95 latency ~31.50 us, P99 latency ~54.30 us, and 100% convergence across all price-to-YTM inversions.

## 7. Trade-Off Analysis & Scalability Limits
- **Trade-Off:** Per-call `ArrayList<CashFlow>` allocation during schedule generation trades slight heap pressure for clean auditability and full cash-flow transparency.
- **10x Scale Bottleneck & Remediation:** At 1M+ bonds/sec, `LocalDate` schedule generation and `Math.pow` calls dominate CPU cycles. **Remediation:** Cache immutable coupon schedules per `(issueDate, maturityDate, frequency, dayCount)` key and parallelize portfolio pricing via Java `CompletableFuture` / `ParallelStream` workers.

## 8. AI Assistance Audit Log (Mandatory)
- **Tools Used:** Gemini was used to scaffold initial Maven configuration, Java records, and ISDA day-count test matrices.
- **Flaw Diagnosed & Fixed:** During initial generation of `ACT/ACT ISDA` in `DayCountCalculator.java`, the AI-generated snippet divided `actualDays` by `366.0` whenever *either* `start.getYear()` or `end.getYear()` was a leap year. This violated ISDA multi-year conventions, causing a ~0.27% pricing drift on bonds spanning 2024–2025. Fixed by splitting the accrual interval at Dec 31 / Jan 1 boundaries and weighting days in each calendar year by its exact day count (`365` vs `366`).
