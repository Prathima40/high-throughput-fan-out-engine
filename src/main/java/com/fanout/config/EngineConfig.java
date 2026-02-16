package com.fanout.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EngineConfig {
    
    @JsonProperty("source")
    private SourceConfig source;
    
    @JsonProperty("sinks")
    private List<SinkConfig> sinks;
    
    @JsonProperty("engine")
    private EngineProperties engine;
    
    @JsonProperty("monitoring")
    private MonitoringConfig monitoring;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SourceConfig {
        @JsonProperty("type")
        private String type; // CSV, JSONL, FIXED_WIDTH
        
        @JsonProperty("path")
        private String path;
        
        @JsonProperty("batch-size")
        @Builder.Default
        private int batchSize = 1000;
        
        @JsonProperty("encoding")
        @Builder.Default
        private String encoding = "UTF-8";
        
        @JsonProperty("schema")
        private Map<String, Object> schema; // For fixed-width format
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SinkConfig {
        @JsonProperty("name")
        private String name; // Unique sink identifier
        
        @JsonProperty("type")
        private String type; // REST_API, GRPC, MESSAGE_QUEUE, WIDE_COLUMN_DB
        
        @JsonProperty("endpoint")
        private String endpoint; // URL or connection string
        
        @JsonProperty("rate-limit")
        @Builder.Default
        private int rateLimit = 100; // requests per second
        
        @JsonProperty("max-retries")
        @Builder.Default
        private int maxRetries = 3;
        
        @JsonProperty("timeout-ms")
        @Builder.Default
        private int timeoutMs = 5000;
        
        @JsonProperty("buffer-size")
        @Builder.Default
        private int bufferSize = 10000; // Backpressure buffer size
        
        @JsonProperty("properties")
        private Map<String, String> properties; // Sink-specific config
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EngineProperties {
        @JsonProperty("thread-pool-size")
        private Integer threadPoolSize; // null = use # of CPU cores
        
        @JsonProperty("use-virtual-threads")
        @Builder.Default
        private boolean useVirtualThreads = true; // Java 19+
        
        @JsonProperty("queue-size")
        @Builder.Default
        private int queueSize = 50000; // Size of input queue
        
        @JsonProperty("enable-dlq")
        @Builder.Default
        private boolean enableDlq = true; // Dead Letter Queue for failures
        
        @JsonProperty("dlq-path")
        private String dlqPath; // Path to store DLQ records
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonitoringConfig {
        @JsonProperty("status-interval-seconds")
        @Builder.Default
        private int statusIntervalSeconds = 5;
        
        @JsonProperty("enable-metrics")
        @Builder.Default
        private boolean enableMetrics = true;
        
        @JsonProperty("log-level")
        @Builder.Default
        private String logLevel = "INFO";
    }
}
