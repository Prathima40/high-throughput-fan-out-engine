package com.fanout.sink.impl;

import com.fanout.sink.BaseSink;
import com.fanout.transformer.Transformer;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Mock REST API Sink - simulates HTTP/2 POST requests to a REST endpoint
 */
@Slf4j
public class RestApiSink extends BaseSink {
    
    private final String endpoint;
    private final AtomicLong successCount = new AtomicLong(0);
    private final AtomicLong failureCount = new AtomicLong(0);
    
    public RestApiSink(String name, int rateLimit, int maxRetries, 
                       Transformer transformer, String endpoint) {
        super(name, "REST_API", rateLimit, maxRetries, transformer);
        this.endpoint = endpoint;
        log.info("REST API Sink created: {} -> {}", name, endpoint);
    }
    
    @Override
    protected boolean doSend(String recordId, Object transformedData) throws Exception {
        try {
            // Simulate HTTP POST request
            String payload = transformedData instanceof String ? 
                    (String) transformedData : transformedData.toString();
            
            // Simulate network request
            simulateNetworkRequest(payload);
            
            successCount.incrementAndGet();
            log.debug("REST API record sent to {} by sink {}", endpoint, name);
            return true;
        } catch (Exception e) {
            failureCount.incrementAndGet();
            log.warn("REST API send failed for record {}: {}", recordId, e.getMessage());
            return false;
        }
    }
    
    private void simulateNetworkRequest(String payload) throws Exception {
        // Simulate network latency (10-50ms)
        long latency = 10 + (System.nanoTime() % 40);
        Thread.sleep(latency / 1_000_000);
        
        // Simulate occasional failures (5% failure rate)
        if (Math.random() < 0.05) {
            throw new Exception("Simulated HTTP error: 503 Service Unavailable");
        }
    }
    
    public long getSuccessCount() {
        return successCount.get();
    }
    
    public long getFailureCount() {
        return failureCount.get();
    }
}
