package com.fanout.monitoring;

import com.fanout.sink.Sink;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class Metrics {
    
    private final long startTime = System.currentTimeMillis();
    private final AtomicLong totalRecordsProcessed = new AtomicLong(0);
    private final AtomicLong totalRecordsSuccessful = new AtomicLong(0);
    private final AtomicLong totalRecordsFailed = new AtomicLong(0);
    
    private final Map<String, AtomicLong> sinkSuccessCount = new HashMap<>();
    private final Map<String, AtomicLong> sinkFailureCount = new HashMap<>();
    
    public void recordProcessed() {
        totalRecordsProcessed.incrementAndGet();
    }
    
    public void recordSuccess(String sinkName) {
        totalRecordsSuccessful.incrementAndGet();
        sinkSuccessCount.computeIfAbsent(sinkName, k -> new AtomicLong(0)).incrementAndGet();
    }
    
    public void recordFailure(String sinkName) {
        totalRecordsFailed.incrementAndGet();
        sinkFailureCount.computeIfAbsent(sinkName, k -> new AtomicLong(0)).incrementAndGet();
    }
    
    public void registerSinks(List<Sink> sinks) {
        for (Sink sink : sinks) {
            sinkSuccessCount.putIfAbsent(sink.getName(), new AtomicLong(0));
            sinkFailureCount.putIfAbsent(sink.getName(), new AtomicLong(0));
        }
    }
    
    public long getTotalRecordsProcessed() {
        return totalRecordsProcessed.get();
    }
    
    public long getTotalRecordsSuccessful() {
        return totalRecordsSuccessful.get();
    }
    
    public long getTotalRecordsFailed() {
        return totalRecordsFailed.get();
    }
    
    public double getThroughputRecordsPerSecond() {
        long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed == 0) return 0;
        return (totalRecordsProcessed.get() / (elapsed / 1000.0));
    }
    
    public Map<String, MetricsSummary> getSinkMetrics() {
        Map<String, MetricsSummary> result = new HashMap<>();
        
        for (String sinkName : sinkSuccessCount.keySet()) {
            long success = sinkSuccessCount.get(sinkName).get();
            long failure = sinkFailureCount.getOrDefault(sinkName, new AtomicLong(0)).get();
            
            result.put(sinkName, MetricsSummary.builder()
                    .sinkName(sinkName)
                    .successCount(success)
                    .failureCount(failure)
                    .totalCount(success + failure)
                    .successRate(success + failure > 0 ? (100.0 * success) / (success + failure) : 0.0)
                    .build());
        }
        
        return result;
    }
    
    public StatusReport getStatusReport() {
        return StatusReport.builder()
                .totalRecordsProcessed(totalRecordsProcessed.get())
                .totalRecordsSuccessful(totalRecordsSuccessful.get())
                .totalRecordsFailed(totalRecordsFailed.get())
                .throughputRecordsPerSecond(getThroughputRecordsPerSecond())
                .sinkMetrics(getSinkMetrics())
                .elapsedTimeSeconds((System.currentTimeMillis() - startTime) / 1000.0)
                .build();
    }
    
    public void printStatusReport() {
        StatusReport report = getStatusReport();
        
        log.info("=== FANOUT ENGINE STATUS ===");
        log.info("Total Records Processed: {}", report.getTotalRecordsProcessed());
        log.info("Successful: {} | Failed: {}", report.getTotalRecordsSuccessful(), report.getTotalRecordsFailed());
        log.info("Throughput: {:.2f} records/sec", report.getThroughputRecordsPerSecond());
        log.info("Elapsed Time: {:.1f}s", report.getElapsedTimeSeconds());
        log.info("--- PER-SINK METRICS ---");
        
        for (Map.Entry<String, MetricsSummary> entry : report.getSinkMetrics().entrySet()) {
            MetricsSummary metrics = entry.getValue();
            log.info("{}: {} success | {} failed | {:.1f}% success rate",
                    metrics.getSinkName(),
                    metrics.getSuccessCount(),
                    metrics.getFailureCount(),
                    metrics.getSuccessRate());
        }
        
        log.info("===========================");
    }
}
