package com.fanout.monitoring;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatusReport {
    private long totalRecordsProcessed;
    private long totalRecordsSuccessful;
    private long totalRecordsFailed;
    private double throughputRecordsPerSecond;
    private double elapsedTimeSeconds;
    private Map<String, MetricsSummary> sinkMetrics;
}
