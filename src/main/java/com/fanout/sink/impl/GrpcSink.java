package com.fanout.sink.impl;

import com.fanout.sink.BaseSink;
import com.fanout.transformer.Transformer;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Mock gRPC Sink - simulates bi-directional or unary streaming gRPC client
 */
@Slf4j
public class GrpcSink extends BaseSink {
    
    private final String endpoint;
    private final AtomicLong successCount = new AtomicLong(0);
    private final AtomicLong failureCount = new AtomicLong(0);
    
    public GrpcSink(String name, int rateLimit, int maxRetries,
                    Transformer transformer, String endpoint) {
        super(name, "GRPC", rateLimit, maxRetries, transformer);
        this.endpoint = endpoint;
        log.info("gRPC Sink created: {} -> {}", name, endpoint);
    }
    
    @Override
    protected boolean doSend(String recordId, Object transformedData) throws Exception {
        try {
            // Simulate gRPC unary call
            byte[] payload = transformedData instanceof byte[] ? 
                    (byte[]) transformedData : transformedData.toString().getBytes();
            
            // Simulate gRPC streaming
            simulateGrpcCall(payload);
            
            successCount.incrementAndGet();
            log.debug("gRPC record sent to {} by sink {}", endpoint, name);
            return true;
        } catch (Exception e) {
            failureCount.incrementAndGet();
            log.warn("gRPC send failed for record {}: {}", recordId, e.getMessage());
            return false;
        }
    }
    
    private void simulateGrpcCall(byte[] payload) throws Exception {
        // Simulate gRPC latency (5-30ms, typically lower than REST)
        long latency = 5 + (System.nanoTime() % 25);
        Thread.sleep(latency / 1_000_000);
        
        // Simulate occasional failures (3% failure rate - gRPC is more reliable)
        if (Math.random() < 0.03) {
            throw new Exception("Simulated gRPC error: UNAVAILABLE");
        }
    }
    
    public long getSuccessCount() {
        return successCount.get();
    }
    
    public long getFailureCount() {
        return failureCount.get();
    }
}
