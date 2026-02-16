package com.fanout.monitoring;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MetricsSummary {
    private String sinkName;
    private long successCount;
    private long failureCount;
    private long totalCount;
    private double successRate;
}
