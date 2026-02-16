package com.fanout.sink;

import com.fanout.model.Record;
import com.fanout.throttle.RateLimiter;
import com.fanout.transformer.Transformer;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Abstract base class for all sinks with built-in rate limiting and retry logic.
 */
@Slf4j
public abstract class BaseSink implements Sink {
    
    @Getter
    protected final String name;
    @Getter
    protected final String type;
    protected final RateLimiter rateLimiter;
    protected final int maxRetries;
    protected final Transformer transformer;
    protected final ExecutorService executor;
    
    protected volatile boolean healthy = true;
    protected volatile boolean shutdown = false;
    
    public BaseSink(String name, String type, int rateLimit, int maxRetries, Transformer transformer) {
        this.name = name;
        this.type = type;
        this.rateLimiter = new RateLimiter(rateLimit);
        this.maxRetries = maxRetries;
        this.transformer = transformer;
        this.executor = Executors.newCachedThreadPool();
        
        log.info("Initialized sink: {} (type: {}, rate limit: {} req/s)", name, type, rateLimit);
    }
    
    @Override
    public CompletableFuture<SinkResult> send(Record record) {
        return CompletableFuture.supplyAsync(() -> {
            if (shutdown) {
                return SinkResult.failure(name, record.getId(), "Sink is shutdown");
            }
            
            return sendWithRetry(record, 0);
        }, executor);
    }
    
    /**
     * Send with retry logic - retries up to maxRetries times on failure.
     */
    private SinkResult sendWithRetry(Record record, int attempt) {
        try {
            // Apply rate limiting
            rateLimiter.acquire();
            
            // Transform the record
            Object transformed = transformer.transform(record);
            
            // Perform the actual send
            boolean success = doSend(record.getId(), transformed);
            
            if (success) {
                log.trace("Record {} sent to sink {} after {} attempts", 
                        record.getId(), name, attempt + 1);
                return SinkResult.builder()
                        .sinkName(name)
                        .recordId(record.getId())
                        .success(true)
                        .retryCount(attempt)
                        .build();
            } else {
                // Retry if we haven't exhausted retries
                if (attempt < maxRetries) {
                    log.debug("Retrying record {} to sink {} (attempt {}/{})", 
                            record.getId(), name, attempt + 1, maxRetries);
                    
                    // Exponential backoff
                    long backoffMs = 100 * (attempt + 1);
                    Thread.sleep(backoffMs);
                    
                    return sendWithRetry(record, attempt + 1);
                } else {
                    healthy = false;
                    return SinkResult.builder()
                            .sinkName(name)
                            .recordId(record.getId())
                            .success(false)
                            .errorMessage("Failed after " + maxRetries + " retries")
                            .retryCount(attempt)
                            .build();
                }
            }
        } catch (Transformer.TransformationException e) {
            log.error("Transformation failed for record {} on sink {}", record.getId(), name, e);
            healthy = false;
            return SinkResult.builder()
                    .sinkName(name)
                    .recordId(record.getId())
                    .success(false)
                    .errorMessage("Transformation error: " + e.getMessage())
                    .retryCount(attempt)
                    .build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return SinkResult.failure(name, record.getId(), "Interrupted: " + e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error sending record {} to sink {}", record.getId(), name, e);
            healthy = false;
            return SinkResult.failure(name, record.getId(), e.getMessage());
        }
    }
    
    /**
     * Subclasses implement the actual send logic here.
     * @return true if successful, false if should retry
     */
    protected abstract boolean doSend(String recordId, Object transformedData) throws Exception;
    
    @Override
    public void shutdown() {
        log.info("Shutting down sink: {}", name);
        shutdown = true;
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    
    @Override
    public boolean isHealthy() {
        return healthy;
    }
    
    @Override
    public void close() {
        shutdown();
    }
}
