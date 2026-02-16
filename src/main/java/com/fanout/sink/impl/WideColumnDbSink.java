package com.fanout.sink.impl;

import com.fanout.sink.BaseSink;
import com.fanout.transformer.Transformer;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Mock Wide-Column DB Sink - simulates UPSERT to Cassandra/Aerospike/DynamoDB/ScyllaDB
 */
@Slf4j
public class WideColumnDbSink extends BaseSink {
    
    private final String connectionString;
    private final String tableName;
    private final AtomicLong successCount = new AtomicLong(0);
    private final AtomicLong failureCount = new AtomicLong(0);
    
    public WideColumnDbSink(String name, int rateLimit, int maxRetries,
                            Transformer transformer, String connectionString, String tableName) {
        super(name, "WIDE_COLUMN_DB", rateLimit, maxRetries, transformer);
        this.connectionString = connectionString;
        this.tableName = tableName;
        log.info("Wide-Column DB Sink created: {} -> {}/{}", name, connectionString, tableName);
    }
    
    @Override
    protected boolean doSend(String recordId, Object transformedData) throws Exception {
        try {
            // Simulate CQL/DynamoDB UPSERT
            simulateDbUpsert(recordId, transformedData);
            
            successCount.incrementAndGet();
            log.debug("Record upserted to {}:{} by sink {}", connectionString, tableName, name);
            return true;
        } catch (Exception e) {
            failureCount.incrementAndGet();
            log.warn("DB upsert failed for record {}: {}", recordId, e.getMessage());
            return false;
        }
    }
    
    private void simulateDbUpsert(String recordId, Object data) throws Exception {
        // Simulate database latency (15-100ms, wider range due to write amplification)
        long latency = 15 + (System.nanoTime() % 85);
        Thread.sleep(latency / 1_000_000);
        
        // Simulate occasional database failures (1% failure rate)
        if (Math.random() < 0.01) {
            throw new Exception("Simulated DB error: WRITE_TIMEOUT");
        }
    }
    
    public long getSuccessCount() {
        return successCount.get();
    }
    
    public long getFailureCount() {
        return failureCount.get();
    }
}
