package com.fanout.sink.impl;

import com.fanout.sink.BaseSink;
import com.fanout.transformer.Transformer;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Mock Message Queue Sink - simulates publishing to Kafka/RabbitMQ topic
 */
@Slf4j
public class MessageQueueSink extends BaseSink {
    
    private final String topic;
    private final AtomicLong successCount = new AtomicLong(0);
    private final AtomicLong failureCount = new AtomicLong(0);
    
    public MessageQueueSink(String name, int rateLimit, int maxRetries,
                            Transformer transformer, String topic) {
        super(name, "MESSAGE_QUEUE", rateLimit, maxRetries, transformer);
        this.topic = topic;
        log.info("Message Queue Sink created: {} -> topic: {}", name, topic);
    }
    
    @Override
    protected boolean doSend(String recordId, Object transformedData) throws Exception {
        try {
            // Simulate message queue publish
            String payload = transformedData instanceof String ? 
                    (String) transformedData : transformedData.toString();
            
            simulateQueuePublish(payload);
            
            successCount.incrementAndGet();
            log.debug("Message queued to topic {} by sink {}", topic, name);
            return true;
        } catch (Exception e) {
            failureCount.incrementAndGet();
            log.warn("Message queue publish failed for record {}: {}", recordId, e.getMessage());
            return false;
        }
    }
    
    private void simulateQueuePublish(String payload) throws Exception {
        // Simulate message broker latency (2-20ms)
        long latency = 2 + (System.nanoTime() % 18);
        Thread.sleep(latency / 1_000_000);
        
        // Simulate occasional broker failures (2% failure rate)
        if (Math.random() < 0.02) {
            throw new Exception("Simulated Kafka broker error: NOT_LEADER_FOR_PARTITION");
        }
    }
    
    public long getSuccessCount() {
        return successCount.get();
    }
    
    public long getFailureCount() {
        return failureCount.get();
    }
}
