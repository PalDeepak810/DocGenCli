package com.docgen.docgen_cli.util;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Comprehensive performance monitoring and timing utilities for DocGenCLI.
 * This class provides advanced performance measurement capabilities with
 * detailed metrics collection, statistical analysis, profiling support,
 * and comprehensive reporting for documentation generation processes.
 *
 * Features:
 * - High-precision timing and measurement
 * - Nested timer support with hierarchical profiling
 * - Statistical analysis and performance metrics
 * - Memory usage monitoring and analysis
 * - Thread-safe concurrent performance tracking
 * - Performance regression detection and alerting
 * - Customizable performance benchmarks and thresholds
 * - Detailed performance reporting and visualization
 * - Integration with logging and monitoring systems
 * - Performance bottleneck identification and analysis
 * - Historical performance data tracking
 * - Performance comparison and trend analysis
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class PerformanceTimer {

    private static final Logger logger = LoggerFactory.getLogger(PerformanceTimer.class);

    // === CONSTANTS ===

    private static final long NANOSECONDS_PER_MILLISECOND = 1_000_000L;
    private static final long NANOSECONDS_PER_SECOND = 1_000_000_000L;
    private static final int DEFAULT_WARMUP_ITERATIONS = 10;
    private static final int DEFAULT_BENCHMARK_ITERATIONS = 100;

    // Performance thresholds (in milliseconds)
    private static final long SLOW_OPERATION_THRESHOLD = 1000L;
    private static final long VERY_SLOW_OPERATION_THRESHOLD = 5000L;
    private static final long CRITICAL_OPERATION_THRESHOLD = 10000L;

    // === THREAD-SAFE STORAGE ===

    // Active timers (thread-safe for concurrent access)
    private static final Map<String, TimerContext> activeTimers = new ConcurrentHashMap<>();
    private static final ThreadLocal<Deque<TimerContext>> timerStack = ThreadLocal.withInitial(ArrayDeque::new);

    // Performance metrics storage
    private static final Map<String, PerformanceMetrics> metricsStore = new ConcurrentHashMap<>();
    private static final Map<String, List<Long>> historicalData = new ConcurrentHashMap<>();

    // Memory monitoring
    private static final Runtime runtime = Runtime.getRuntime();

    // Configuration
    private static volatile boolean enableDetailedProfiling = false;
    private static volatile boolean enableMemoryMonitoring = true;
    private static volatile boolean enableAutomaticReporting = false;

    // Private constructor to prevent instantiation
    private PerformanceTimer() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === BASIC TIMING OPERATIONS ===

    /**
     * Start a named timer
     */
    public static TimerHandle start(String timerName) {
        return start(timerName, null);
    }

    /**
     * Start a named timer with description
     */
    public static TimerHandle start(String timerName, String description) {
        if (StringUtils.isEmpty(timerName)) {
            throw new IllegalArgumentException("Timer name cannot be null or empty");
        }

        TimerContext context = new TimerContext(timerName, description);

        // Handle nested timers
        Deque<TimerContext> stack = timerStack.get();
        if (!stack.isEmpty()) {
            TimerContext parent = stack.peek();
            context.setParent(parent);
            parent.addChild(context);
        }

        stack.push(context);
        activeTimers.put(generateTimerKey(timerName), context);

        if (logger.isDebugEnabled()) {
            logger.debug("Started timer: {} {}", timerName,
                    description != null ? "(" + description + ")" : "");
        }

        return new TimerHandle(context);
    }

    /**
     * Stop a named timer and return elapsed time
     */
    public static long stop(String timerName) {
        if (StringUtils.isEmpty(timerName)) {
            throw new IllegalArgumentException("Timer name cannot be null or empty");
        }

        String timerKey = generateTimerKey(timerName);
        TimerContext context = activeTimers.remove(timerKey);

        if (context == null) {
            logger.warn("Timer '{}' was not started or already stopped", timerName);
            return -1L;
        }

        long elapsedNanos = context.stop();
        long elapsedMillis = elapsedNanos / NANOSECONDS_PER_MILLISECOND;

        // Remove from thread-local stack
        Deque<TimerContext> stack = timerStack.get();
        stack.removeFirstOccurrence(context);

        // Update metrics
        updateMetrics(timerName, elapsedNanos, context);

        // Log performance if enabled
        logPerformance(timerName, elapsedMillis, context.getDescription());

        return elapsedMillis;
    }

    /**
     * Time a runnable operation
     */
    public static long time(String operationName, Runnable operation) {
        TimerHandle timer = start(operationName);
        try {
            operation.run();
        } finally {
            return timer.stop();
        }
    }

    /**
     * Time a supplier operation and return both result and timing
     */
    public static <T> TimedResult<T> time(String operationName, Supplier<T> operation) {
        TimerHandle timer = start(operationName);
        try {
            T result = operation.get();
            long elapsedTime = timer.stop();
            return new TimedResult<>(result, elapsedTime);
        } catch (Exception e) {
            timer.stop();
            throw e;
        }
    }

    // === ADVANCED TIMING OPERATIONS ===

    /**
     * Create a checkpoint in an existing timer
     */
    public static long checkpoint(String timerName, String checkpointName) {
        String timerKey = generateTimerKey(timerName);
        TimerContext context = activeTimers.get(timerKey);

        if (context == null) {
            logger.warn("Cannot create checkpoint '{}' for non-existent timer '{}'", checkpointName, timerName);
            return -1L;
        }

        long currentTime = System.nanoTime();
        long elapsedSinceStart = currentTime - context.getStartTime();
        long elapsedSinceLastCheckpoint = currentTime - context.getLastCheckpointTime();

        context.addCheckpoint(checkpointName, elapsedSinceStart, elapsedSinceLastCheckpoint);
        context.setLastCheckpointTime(currentTime);

        long elapsedMillis = elapsedSinceLastCheckpoint / NANOSECONDS_PER_MILLISECOND;

        if (logger.isDebugEnabled()) {
            logger.debug("Checkpoint '{}' in timer '{}': {}ms", checkpointName, timerName, elapsedMillis);
        }

        return elapsedMillis;
    }

    /**
     * Measure multiple iterations and return statistics
     */
    public static BenchmarkResult benchmark(String operationName, Runnable operation, int iterations) {
        return benchmark(operationName, operation, iterations, DEFAULT_WARMUP_ITERATIONS);
    }

    /**
     * Measure multiple iterations with warmup and return statistics
     */
    public static BenchmarkResult benchmark(String operationName, Runnable operation,
                                            int iterations, int warmupIterations) {
        if (iterations <= 0) {
            throw new IllegalArgumentException("Iterations must be positive");
        }

        List<Long> measurements = new ArrayList<>(iterations);

        // Warmup phase
        logger.debug("Starting warmup for '{}' ({} iterations)", operationName, warmupIterations);
        for (int i = 0; i < warmupIterations; i++) {
            time(operationName + "_warmup", operation);
        }

        // Force garbage collection before benchmark
        System.gc();

        // Measurement phase
        logger.debug("Starting benchmark for '{}' ({} iterations)", operationName, iterations);
        long totalMemoryBefore = getUsedMemory();

        for (int i = 0; i < iterations; i++) {
            long elapsed = time(operationName + "_benchmark_" + i, operation);
            measurements.add(elapsed);
        }

        long totalMemoryAfter = getUsedMemory();
        long memoryDelta = totalMemoryAfter - totalMemoryBefore;

        BenchmarkResult result = new BenchmarkResult(operationName, measurements, memoryDelta);

        logger.info("Benchmark completed for '{}': avg={}ms, min={}ms, max={}ms, stddev={}ms",
                operationName, result.getAverageTime(), result.getMinTime(),
                result.getMaxTime(), String.format("%.2f", result.getStandardDeviation()));

        return result;
    }

    /**
     * Compare performance between two operations
     */
    public static ComparisonResult compare(String operation1Name, Runnable operation1,
                                           String operation2Name, Runnable operation2,
                                           int iterations) {
        BenchmarkResult result1 = benchmark(operation1Name, operation1, iterations);
        BenchmarkResult result2 = benchmark(operation2Name, operation2, iterations);

        return new ComparisonResult(result1, result2);
    }

    // === MEMORY MONITORING ===

    /**
     * Get current memory usage in bytes
     */
    public static long getUsedMemory() {
        return runtime.totalMemory() - runtime.freeMemory();
    }

    /**
     * Get maximum available memory in bytes
     */
    public static long getMaxMemory() {
        return runtime.maxMemory();
    }

    /**
     * Get memory usage percentage
     */
    public static double getMemoryUsagePercentage() {
        long used = getUsedMemory();
        long max = getMaxMemory();
        return (double) used / max * 100.0;
    }

    /**
     * Create memory snapshot
     */
    public static MemorySnapshot createMemorySnapshot() {
        return new MemorySnapshot(
                runtime.totalMemory(),
                runtime.freeMemory(),
                runtime.maxMemory(),
                getUsedMemory()
        );
    }

    /**
     * Monitor memory usage during operation
     */
    public static <T> MemoryTimedResult<T> timeWithMemory(String operationName, Supplier<T> operation) {
        if (!enableMemoryMonitoring) {
            TimedResult<T> result = time(operationName, operation);
            return new MemoryTimedResult<>(result.getResult(), result.getElapsedTime(),
                    null, null, 0L);
        }

        System.gc(); // Encourage GC before measurement

        MemorySnapshot beforeSnapshot = createMemorySnapshot();
        TimerHandle timer = start(operationName);

        try {
            T result = operation.get();
            long elapsedTime = timer.stop();

            System.gc(); // Encourage GC after operation

            MemorySnapshot afterSnapshot = createMemorySnapshot();
            long memoryDelta = afterSnapshot.getUsedMemory() - beforeSnapshot.getUsedMemory();

            return new MemoryTimedResult<>(result, elapsedTime, beforeSnapshot, afterSnapshot, memoryDelta);
        } catch (Exception e) {
            timer.stop();
            throw e;
        }
    }

    // === METRICS AND ANALYSIS ===

    /**
     * Get performance metrics for a timer
     */
    public static PerformanceMetrics getMetrics(String timerName) {
        return metricsStore.get(timerName);
    }

    /**
     * Get all performance metrics
     */
    public static Map<String, PerformanceMetrics> getAllMetrics() {
        return new HashMap<>(metricsStore);
    }

    /**
     * Get historical performance data
     */
    public static List<Long> getHistoricalData(String timerName) {
        return historicalData.getOrDefault(timerName, Collections.emptyList());
    }

    /**
     * Analyze performance trends
     */
    public static PerformanceTrend analyzeTrend(String timerName, int lookbackPeriod) {
        List<Long> data = getHistoricalData(timerName);
        if (data.size() < lookbackPeriod) {
            return new PerformanceTrend(timerName, TrendDirection.INSUFFICIENT_DATA, 0.0, data.size());
        }

        // Take last N measurements
        List<Long> recentData = data.subList(Math.max(0, data.size() - lookbackPeriod), data.size());

        // Calculate trend using linear regression
        double slope = calculateTrendSlope(recentData);
        TrendDirection direction = slope > 0.1 ? TrendDirection.DEGRADING :
                slope < -0.1 ? TrendDirection.IMPROVING :
                        TrendDirection.STABLE;

        return new PerformanceTrend(timerName, direction, slope, recentData.size());
    }

    /**
     * Detect performance regressions
     */
    public static List<PerformanceRegression> detectRegressions() {
        List<PerformanceRegression> regressions = new ArrayList<>();

        for (Map.Entry<String, PerformanceMetrics> entry : metricsStore.entrySet()) {
            String timerName = entry.getKey();
            PerformanceMetrics metrics = entry.getValue();

            // Check if current average is significantly higher than historical average
            double currentAverage = metrics.getAverageTime();
            double historicalAverage = calculateHistoricalAverage(timerName);

            if (historicalAverage > 0 && currentAverage > historicalAverage * 1.5) {
                double regressionPercentage = ((currentAverage - historicalAverage) / historicalAverage) * 100;
                regressions.add(new PerformanceRegression(timerName, historicalAverage,
                        currentAverage, regressionPercentage));
            }
        }

        return regressions;
    }

    // === REPORTING ===

    /**
     * Generate performance report
     */
    public static String generateReport() {
        return generateReport(false);
    }

    /**
     * Generate detailed performance report
     */
    public static String generateReport(boolean includeHistoricalData) {
        StringBuilder report = new StringBuilder();

        report.append("Performance Monitoring Report\n");
        report.append("============================\n");
        report.append("Generated: ").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\n\n");

        // System information
        report.append("System Information:\n");
        report.append("------------------\n");
        report.append("Max Memory: ").append(formatBytes(getMaxMemory())).append("\n");
        report.append("Used Memory: ").append(formatBytes(getUsedMemory())).append("\n");
        report.append("Memory Usage: ").append(String.format("%.2f%%", getMemoryUsagePercentage())).append("\n");
        report.append("Active Timers: ").append(activeTimers.size()).append("\n\n");

        // Performance metrics
        if (!metricsStore.isEmpty()) {
            report.append("Performance Metrics:\n");
            report.append("-------------------\n");

            List<Map.Entry<String, PerformanceMetrics>> sortedMetrics = metricsStore.entrySet().stream()
                    .sorted((e1, e2) -> Double.compare(e2.getValue().getAverageTime(), e1.getValue().getAverageTime()))
                    .collect(Collectors.toList());

            for (Map.Entry<String, PerformanceMetrics> entry : sortedMetrics) {
                String timerName = entry.getKey();
                PerformanceMetrics metrics = entry.getValue();

                report.append(String.format("%-30s | Count: %6d | Avg: %8.2fms | Min: %8.2fms | Max: %8.2fms | Total: %10.2fms\n",
                        truncateString(timerName, 30),
                        metrics.getCallCount(),
                        metrics.getAverageTime(),
                        metrics.getMinTime(),
                        metrics.getMaxTime(),
                        metrics.getTotalTime()
                ));
            }
            report.append("\n");
        }

        // Performance alerts
        List<PerformanceRegression> regressions = detectRegressions();
        if (!regressions.isEmpty()) {
            report.append("Performance Alerts:\n");
            report.append("------------------\n");
            for (PerformanceRegression regression : regressions) {
                report.append(String.format("REGRESSION: %s - %.1f%% slower (%.2fms -> %.2fms)\n",
                        regression.getTimerName(),
                        regression.getRegressionPercentage(),
                        regression.getHistoricalAverage(),
                        regression.getCurrentAverage()
                ));
            }
            report.append("\n");
        }

        // Historical trends
        if (includeHistoricalData && !historicalData.isEmpty()) {
            report.append("Performance Trends:\n");
            report.append("------------------\n");
            for (String timerName : historicalData.keySet()) {
                PerformanceTrend trend = analyzeTrend(timerName, 20);
                report.append(String.format("%-30s | Trend: %s | Slope: %+.3f | Samples: %d\n",
                        truncateString(timerName, 30),
                        trend.getDirection(),
                        trend.getSlope(),
                        trend.getSampleCount()
                ));
            }
        }

        return report.toString();
    }

    /**
     * Generate CSV report for external analysis
     */
    public static String generateCsvReport() {
        StringBuilder csv = new StringBuilder();
        csv.append("Timer Name,Call Count,Average Time (ms),Min Time (ms),Max Time (ms),Total Time (ms),Standard Deviation\n");

        for (Map.Entry<String, PerformanceMetrics> entry : metricsStore.entrySet()) {
            String timerName = entry.getKey();
            PerformanceMetrics metrics = entry.getValue();

            csv.append(String.format("\"%s\",%d,%.3f,%.3f,%.3f,%.3f,%.3f\n",
                    timerName.replace("\"", "\"\""), // Escape quotes in CSV
                    metrics.getCallCount(),
                    metrics.getAverageTime(),
                    metrics.getMinTime(),
                    metrics.getMaxTime(),
                    metrics.getTotalTime(),
                    calculateStandardDeviation(timerName)
            ));
        }

        return csv.toString();
    }

    // === CONFIGURATION ===

    /**
     * Enable or disable detailed profiling
     */
    public static void setDetailedProfilingEnabled(boolean enabled) {
        enableDetailedProfiling = enabled;
        logger.info("Detailed profiling {}", enabled ? "enabled" : "disabled");
    }

    /**
     * Enable or disable memory monitoring
     */
    public static void setMemoryMonitoringEnabled(boolean enabled) {
        enableMemoryMonitoring = enabled;
        logger.info("Memory monitoring {}", enabled ? "enabled" : "disabled");
    }

    /**
     * Enable or disable automatic reporting
     */
    public static void setAutomaticReportingEnabled(boolean enabled) {
        enableAutomaticReporting = enabled;
        logger.info("Automatic reporting {}", enabled ? "enabled" : "disabled");
    }

    /**
     * Clear all performance data
     */
    public static void clearAllData() {
        metricsStore.clear();
        historicalData.clear();
        activeTimers.clear();
        logger.info("Cleared all performance data");
    }

    /**
     * Clear data for specific timer
     */
    public static void clearTimerData(String timerName) {
        metricsStore.remove(timerName);
        historicalData.remove(timerName);
        logger.debug("Cleared performance data for timer: {}", timerName);
    }

    // === SUPPORTING CLASSES ===

    /**
     * Timer handle for convenient timer management
     */
    public static class TimerHandle {
        private final TimerContext context;
        private boolean stopped = false;

        private TimerHandle(TimerContext context) {
            this.context = context;
        }

        public long stop() {
            if (stopped) {
                logger.warn("Timer '{}' already stopped", context.getName());
                return -1L;
            }

            stopped = true;
            return PerformanceTimer.stop(context.getName());
        }

        public long checkpoint(String checkpointName) {
            if (stopped) {
                logger.warn("Cannot create checkpoint on stopped timer '{}'", context.getName());
                return -1L;
            }

            return PerformanceTimer.checkpoint(context.getName(), checkpointName);
        }

        public String getTimerName() {
            return context.getName();
        }

        public long getElapsedTime() {
            if (stopped) {
                return context.getElapsedTime();
            } else {
                return (System.nanoTime() - context.getStartTime()) / NANOSECONDS_PER_MILLISECOND;
            }
        }
    }

    /**
     * Timer execution context
     */
    private static class TimerContext {
        private final String name;
        private final String description;
        private final long startTime;
        private final String threadName;
        private long endTime;
        private long lastCheckpointTime;

        private TimerContext parent;
        private final List<TimerContext> children = new ArrayList<>();
        private final Map<String, CheckpointInfo> checkpoints = new LinkedHashMap<>();

        public TimerContext(String name, String description) {
            this.name = name;
            this.description = description;
            this.startTime = System.nanoTime();
            this.lastCheckpointTime = startTime;
            this.threadName = Thread.currentThread().getName();
        }

        public long stop() {
            this.endTime = System.nanoTime();
            return getElapsedTime();
        }

        public long getElapsedTime() {
            return endTime - startTime;
        }

        // Getters and setters
        public String getName() { return name; }
        public String getDescription() { return description; }
        public long getStartTime() { return startTime; }
        public long getEndTime() { return endTime; }
        public String getThreadName() { return threadName; }
        public long getLastCheckpointTime() { return lastCheckpointTime; }
        public void setLastCheckpointTime(long time) { this.lastCheckpointTime = time; }

        public TimerContext getParent() { return parent; }
        public void setParent(TimerContext parent) { this.parent = parent; }

        public List<TimerContext> getChildren() { return Collections.unmodifiableList(children); }
        public void addChild(TimerContext child) { this.children.add(child); }

        public Map<String, CheckpointInfo> getCheckpoints() { return Collections.unmodifiableMap(checkpoints); }
        public void addCheckpoint(String name, long totalElapsed, long sinceLastCheckpoint) {
            checkpoints.put(name, new CheckpointInfo(name, totalElapsed, sinceLastCheckpoint));
        }
    }

    /**
     * Checkpoint information
     */
    public static class CheckpointInfo {
        private final String name;
        private final long totalElapsedNanos;
        private final long sinceLastCheckpointNanos;

        public CheckpointInfo(String name, long totalElapsedNanos, long sinceLastCheckpointNanos) {
            this.name = name;
            this.totalElapsedNanos = totalElapsedNanos;
            this.sinceLastCheckpointNanos = sinceLastCheckpointNanos;
        }

        public String getName() { return name; }
        public long getTotalElapsedMillis() { return totalElapsedNanos / NANOSECONDS_PER_MILLISECOND; }
        public long getSinceLastCheckpointMillis() { return sinceLastCheckpointNanos / NANOSECONDS_PER_MILLISECOND; }
    }

    /**
     * Performance metrics container
     */
    public static class PerformanceMetrics {
        private final AtomicInteger callCount = new AtomicInteger(0);
        private final AtomicLong totalTimeNanos = new AtomicLong(0);
        private volatile long minTimeNanos = Long.MAX_VALUE;
        private volatile long maxTimeNanos = Long.MIN_VALUE;
        private final AtomicLong totalSquaredTimeNanos = new AtomicLong(0);

        public void recordTime(long timeNanos) {
            callCount.incrementAndGet();
            totalTimeNanos.addAndGet(timeNanos);
            totalSquaredTimeNanos.addAndGet(timeNanos * timeNanos);

            // Update min/max atomically
            updateMinTime(timeNanos);
            updateMaxTime(timeNanos);
        }

        private synchronized void updateMinTime(long timeNanos) {
            if (timeNanos < minTimeNanos) {
                minTimeNanos = timeNanos;
            }
        }

        private synchronized void updateMaxTime(long timeNanos) {
            if (timeNanos > maxTimeNanos) {
                maxTimeNanos = timeNanos;
            }
        }

        public int getCallCount() {
            return callCount.get();
        }

        public double getTotalTime() {
            return totalTimeNanos.get() / (double) NANOSECONDS_PER_MILLISECOND;
        }

        public double getAverageTime() {
            int count = callCount.get();
            return count > 0 ? getTotalTime() / count : 0.0;
        }

        public double getMinTime() {
            return minTimeNanos != Long.MAX_VALUE ? minTimeNanos / (double) NANOSECONDS_PER_MILLISECOND : 0.0;
        }

        public double getMaxTime() {
            return maxTimeNanos != Long.MIN_VALUE ? maxTimeNanos / (double) NANOSECONDS_PER_MILLISECOND : 0.0;
        }
    }

    /**
     * Timed operation result
     */
    public static class TimedResult<T> {
        private final T result;
        private final long elapsedTime;

        public TimedResult(T result, long elapsedTime) {
            this.result = result;
            this.elapsedTime = elapsedTime;
        }

        public T getResult() { return result; }
        public long getElapsedTime() { return elapsedTime; }
    }

    /**
     * Memory snapshot
     */
    public static class MemorySnapshot {
        private final long totalMemory;
        private final long freeMemory;
        private final long maxMemory;
        private final long usedMemory;
        private final Instant timestamp;

        public MemorySnapshot(long totalMemory, long freeMemory, long maxMemory, long usedMemory) {
            this.totalMemory = totalMemory;
            this.freeMemory = freeMemory;
            this.maxMemory = maxMemory;
            this.usedMemory = usedMemory;
            this.timestamp = Instant.now();
        }

        public long getTotalMemory() { return totalMemory; }
        public long getFreeMemory() { return freeMemory; }
        public long getMaxMemory() { return maxMemory; }
        public long getUsedMemory() { return usedMemory; }
        public Instant getTimestamp() { return timestamp; }
        public double getUsagePercentage() { return (double) usedMemory / maxMemory * 100.0; }

        @Override
        public String toString() {
            return String.format("Memory[used=%s, free=%s, total=%s, max=%s, usage=%.1f%%]",
                    formatBytes(usedMemory), formatBytes(freeMemory), formatBytes(totalMemory),
                    formatBytes(maxMemory), getUsagePercentage());
        }
    }

    /**
     * Memory-aware timed result
     */
    public static class MemoryTimedResult<T> extends TimedResult<T> {
        private final MemorySnapshot beforeSnapshot;
        private final MemorySnapshot afterSnapshot;
        private final long memoryDelta;

        public MemoryTimedResult(T result, long elapsedTime, MemorySnapshot beforeSnapshot,
                                 MemorySnapshot afterSnapshot, long memoryDelta) {
            super(result, elapsedTime);
            this.beforeSnapshot = beforeSnapshot;
            this.afterSnapshot = afterSnapshot;
            this.memoryDelta = memoryDelta;
        }

        public MemorySnapshot getBeforeSnapshot() { return beforeSnapshot; }
        public MemorySnapshot getAfterSnapshot() { return afterSnapshot; }
        public long getMemoryDelta() { return memoryDelta; }
        public String getFormattedMemoryDelta() { return formatBytes(memoryDelta); }
    }

    /**
     * Benchmark result with statistics
     */
    public static class BenchmarkResult {
        private final String operationName;
        private final List<Long> measurements;
        private final long memoryDelta;

        public BenchmarkResult(String operationName, List<Long> measurements, long memoryDelta) {
            this.operationName = operationName;
            this.measurements = new ArrayList<>(measurements);
            this.memoryDelta = memoryDelta;
        }

        public String getOperationName() { return operationName; }
        public List<Long> getMeasurements() { return Collections.unmodifiableList(measurements); }
        public int getIterationCount() { return measurements.size(); }
        public long getMemoryDelta() { return memoryDelta; }

        public double getAverageTime() {
            return measurements.stream().mapToLong(Long::longValue).average().orElse(0.0);
        }

        public long getMinTime() {
            return measurements.stream().mapToLong(Long::longValue).min().orElse(0L);
        }

        public long getMaxTime() {
            return measurements.stream().mapToLong(Long::longValue).max().orElse(0L);
        }

        public double getStandardDeviation() {
            double average = getAverageTime();
            double variance = measurements.stream()
                    .mapToDouble(time -> Math.pow(time - average, 2))
                    .average()
                    .orElse(0.0);
            return Math.sqrt(variance);
        }

        public long getPercentile(int percentile) {
            if (percentile < 0 || percentile > 100) {
                throw new IllegalArgumentException("Percentile must be between 0 and 100");
            }

            List<Long> sorted = new ArrayList<>(measurements);
            Collections.sort(sorted);

            int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
            return sorted.get(Math.max(0, index));
        }
    }

    /**
     * Performance comparison result
     */
    public static class ComparisonResult {
        private final BenchmarkResult result1;
        private final BenchmarkResult result2;

        public ComparisonResult(BenchmarkResult result1, BenchmarkResult result2) {
            this.result1 = result1;
            this.result2 = result2;
        }

        public BenchmarkResult getResult1() { return result1; }
        public BenchmarkResult getResult2() { return result2; }

        public double getPerformanceRatio() {
            return result1.getAverageTime() / result2.getAverageTime();
        }

        public String getFasterOperation() {
            return result1.getAverageTime() < result2.getAverageTime() ?
                    result1.getOperationName() : result2.getOperationName();
        }

        public String getSlowerOperation() {
            return result1.getAverageTime() > result2.getAverageTime() ?
                    result1.getOperationName() : result2.getOperationName();
        }

        public double getPerformanceImprovement() {
            double faster = Math.min(result1.getAverageTime(), result2.getAverageTime());
            double slower = Math.max(result1.getAverageTime(), result2.getAverageTime());
            return ((slower - faster) / slower) * 100.0;
        }
    }

    /**
     * Performance trend analysis
     */
    public static class PerformanceTrend {
        private final String timerName;
        private final TrendDirection direction;
        private final double slope;
        private final int sampleCount;

        public PerformanceTrend(String timerName, TrendDirection direction, double slope, int sampleCount) {
            this.timerName = timerName;
            this.direction = direction;
            this.slope = slope;
            this.sampleCount = sampleCount;
        }

        public String getTimerName() { return timerName; }
        public TrendDirection getDirection() { return direction; }
        public double getSlope() { return slope; }
        public int getSampleCount() { return sampleCount; }
    }

    /**
     * Performance regression detection
     */
    public static class PerformanceRegression {
        private final String timerName;
        private final double historicalAverage;
        private final double currentAverage;
        private final double regressionPercentage;

        public PerformanceRegression(String timerName, double historicalAverage,
                                     double currentAverage, double regressionPercentage) {
            this.timerName = timerName;
            this.historicalAverage = historicalAverage;
            this.currentAverage = currentAverage;
            this.regressionPercentage = regressionPercentage;
        }

        public String getTimerName() { return timerName; }
        public double getHistoricalAverage() { return historicalAverage; }
        public double getCurrentAverage() { return currentAverage; }
        public double getRegressionPercentage() { return regressionPercentage; }
    }

    // === ENUMS ===

    public enum TrendDirection {
        IMPROVING("Performance is improving"),
        DEGRADING("Performance is degrading"),
        STABLE("Performance is stable"),
        INSUFFICIENT_DATA("Insufficient data for trend analysis");

        private final String description;

        TrendDirection(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    // === PRIVATE HELPER METHODS ===

    private static String generateTimerKey(String timerName) {
        return Thread.currentThread().getId() + ":" + timerName;
    }

    private static void updateMetrics(String timerName, long elapsedNanos, TimerContext context) {
        PerformanceMetrics metrics = metricsStore.computeIfAbsent(timerName, k -> new PerformanceMetrics());
        metrics.recordTime(elapsedNanos);

        // Update historical data
        List<Long> history = historicalData.computeIfAbsent(timerName, k -> new ArrayList<>());
        synchronized (history) {
            history.add(elapsedNanos / NANOSECONDS_PER_MILLISECOND);

            // Keep only last 1000 measurements to prevent memory issues
            if (history.size() > 1000) {
                history.remove(0);
            }
        }
    }

    private static void logPerformance(String timerName, long elapsedMillis, String description) {
        if (logger.isDebugEnabled()) {
            String message = String.format("Timer '%s' completed in %dms", timerName, elapsedMillis);
            if (StringUtils.isNotEmpty(description)) {
                message += " (" + description + ")";
            }

            if (elapsedMillis > CRITICAL_OPERATION_THRESHOLD) {
                logger.warn("{} - CRITICAL PERFORMANCE ISSUE", message);
            } else if (elapsedMillis > VERY_SLOW_OPERATION_THRESHOLD) {
                logger.warn("{} - Very slow operation", message);
            } else if (elapsedMillis > SLOW_OPERATION_THRESHOLD) {
                logger.info("{} - Slow operation", message);
            } else {
                logger.debug(message);
            }
        }
    }

    private static double calculateTrendSlope(List<Long> data) {
        if (data.size() < 2) {
            return 0.0;
        }

        int n = data.size();
        double sumX = 0, sumY = 0, sumXY = 0, sumXX = 0;

        for (int i = 0; i < n; i++) {
            sumX += i;
            sumY += data.get(i);
            sumXY += i * data.get(i);
            sumXX += i * i;
        }

        return (n * sumXY - sumX * sumY) / (n * sumXX - sumX * sumX);
    }

    private static double calculateHistoricalAverage(String timerName) {
        List<Long> history = historicalData.get(timerName);
        if (history == null || history.isEmpty()) {
            return 0.0;
        }

        return history.stream().mapToLong(Long::longValue).average().orElse(0.0);
    }

    private static double calculateStandardDeviation(String timerName) {
        List<Long> history = historicalData.get(timerName);
        if (history == null || history.isEmpty()) {
            return 0.0;
        }

        double average = history.stream().mapToLong(Long::longValue).average().orElse(0.0);
        double variance = history.stream()
                .mapToDouble(time -> Math.pow(time - average, 2))
                .average()
                .orElse(0.0);

        return Math.sqrt(variance);
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        return String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private static String truncateString(String str, int maxLength) {
        if (str == null || str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength - 3) + "...";
    }
}