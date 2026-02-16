package com.fanout.sink;

import com.fanout.model.Record;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.concurrent.CompletableFuture;

public interface Sink extends AutoCloseable {
    
    /**
     * Send a record to this sink asynchronously.
     * @param record The record to send
     * @return CompletableFuture that completes when the send is done
     */
    CompletableFuture<SinkResult> send(Record record);
    
    /**
     * Get the name of this sink
     */
    String getName();
    
    /**
     * Get the type of this sink
     */
    String getType();
    
    /**
     * Indicate that no more records will be sent
     */
    void shutdown();
    
    /**
     * Check if the sink is healthy
     */
    boolean isHealthy();
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class SinkResult {
        private String sinkName;
        private String recordId;
        private boolean success;
        private String errorMessage;
        private long timestamp = System.currentTimeMillis();
        private int retryCount = 0;
        
        public static SinkResult success(String sinkName, String recordId) {
            return SinkResult.builder()
                    .sinkName(sinkName)
                    .recordId(recordId)
                    .success(true)
                    .timestamp(System.currentTimeMillis())
                    .build();
        }
        
        public static SinkResult failure(String sinkName, String recordId, String errorMessage) {
            return SinkResult.builder()
                    .sinkName(sinkName)
                    .recordId(recordId)
                    .success(false)
                    .errorMessage(errorMessage)
                    .timestamp(System.currentTimeMillis())
                    .build();
        }
    }
}
