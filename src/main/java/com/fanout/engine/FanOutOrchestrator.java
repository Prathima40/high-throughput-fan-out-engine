package com.fanout.engine;

import com.fanout.config.EngineConfig;
import com.fanout.dlq.DeadLetterQueue;
import com.fanout.model.Record;
import com.fanout.monitoring.Metrics;
import com.fanout.reader.ReaderFactory;
import com.fanout.reader.SourceReader;
import com.fanout.sink.Sink;
import com.fanout.sink.Sink.SinkResult;
import com.fanout.sink.SinkFactory;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * Core orchestrator that manages the entire fan-out process.
 * Responsible for:
 * - Reading from source
 * - Fanning out to multiple sinks
 * - Managing backpressure with blocking queues
 * - Handling retries and DLQ
 * - Monitoring and reporting metrics
 */
@Slf4j
public class FanOutOrchestrator {
    
    private final EngineConfig config;
    private final Metrics metrics;
    private final DeadLetterQueue dlq;
    private final BlockingQueue<Record> inputQueue;
    private final List<Sink> sinks;
    private final ExecutorService mainExecutor;
    private final ScheduledExecutorService scheduledExecutor;
    
    private volatile boolean running = false;
    private final Object lockObject = new Object();
    
    public FanOutOrchestrator(EngineConfig config) throws Exception {
        this.config = config;
        this.metrics = new Metrics();
        this.inputQueue = new LinkedBlockingQueue<>(config.getEngine().getQueueSize());
        this.sinks = new ArrayList<>();
        this.dlq = config.getEngine().isEnableDlq() ? 
                new DeadLetterQueue(config.getEngine().getDlqPath()) : null;
        
        // Initialize executor service
        ExecutorService executor = null;
        if (config.getEngine().isUseVirtualThreads() && isJava21OrLater()) {
            try {
                // Use reflection to call newVirtualThreadPerTaskExecutor for Java 21+
                executor = (ExecutorService) Executors.class.getMethod("newVirtualThreadPerTaskExecutor").invoke(null);
                log.info("Using Virtual Threads for concurrency");
            } catch (Exception e) {
                log.warn("Failed to create virtual thread executor, falling back to thread pool", e);
            }
        }
        
        if (executor == null) {
            int threadPoolSize = config.getEngine().getThreadPoolSize();
            if (threadPoolSize <= 0) {
                threadPoolSize = Runtime.getRuntime().availableProcessors();
            }
            executor = Executors.newFixedThreadPool(threadPoolSize);
            log.info("Using fixed thread pool with {} threads", threadPoolSize);
        }
        this.mainExecutor = executor;
        
        this.scheduledExecutor = Executors.newScheduledThreadPool(2);
        
        initializeSinks();
        metrics.registerSinks(sinks);
        
        log.info("FanOutOrchestrator initialized with {} sinks", sinks.size());
    }
    
    private void initializeSinks() throws Exception {
        for (EngineConfig.SinkConfig sinkConfig : config.getSinks()) {
            Sink sink = SinkFactory.createSink(sinkConfig);
            sinks.add(sink);
        }
    }
    
    private boolean isJava21OrLater() {
        String version = System.getProperty("java.version");
        try {
            int major = Integer.parseInt(version.split("\\.")[0]);
            return major >= 21;
        } catch (Exception e) {
            return false;
        }
    }
    
    public void start() throws Exception {
        synchronized (lockObject) {
            if (running) {
                throw new IllegalStateException("Orchestrator is already running");
            }
            running = true;
        }
        
        log.info("Starting FanOutOrchestrator...");
        
        // Start reader thread
        mainExecutor.submit(this::readFromSource);
        
        // Start fan-out workers
        for (int i = 0; i < sinks.size(); i++) {
            mainExecutor.submit(this::fanOutWorker);
        }
        
        // Start monitoring thread
        scheduledExecutor.scheduleAtFixedRate(
                metrics::printStatusReport,
                config.getMonitoring().getStatusIntervalSeconds(),
                config.getMonitoring().getStatusIntervalSeconds(),
                TimeUnit.SECONDS
        );
    }
    
    private void readFromSource() {
        try (SourceReader reader = ReaderFactory.createReader(config.getSource())) {
            reader.readRecords(record -> {
                try {
                    inputQueue.put(record);
                    metrics.recordProcessed();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.error("Interrupted while queuing record", e);
                }
            });
            
            // Signal end of input
            for (int i = 0; i < sinks.size(); i++) {
                inputQueue.put(new Record()); // Poison pill
            }
            
            log.info("Finished reading {} records from source", reader.getRecordCount());
        } catch (Exception e) {
            log.error("Error reading from source", e);
        }
    }
    
    private void fanOutWorker() {
        try {
            while (running) {
                Record record = inputQueue.poll(5, TimeUnit.SECONDS);
                
                if (record == null) {
                    continue;
                }
                
                // Check for poison pill (empty record with no data)
                if (record.getData().isEmpty() && record.getId() != null) {
                    break;
                }
                
                // Fan out to all sinks in parallel
                List<CompletableFuture<SinkResult>> futures = sinks.stream()
                        .map(sink -> sink.send(record))
                        .collect(Collectors.toList());
                
                // Wait for all sinks to complete
                CompletableFuture<Void> allOf = CompletableFuture.allOf(
                        futures.toArray(new CompletableFuture[0])
                );
                
                try {
                    allOf.get(30, TimeUnit.SECONDS);
                    
                    // Process results
                    for (CompletableFuture<SinkResult> future : futures) {
                        try {
                            SinkResult result = future.get();
                            if (result.isSuccess()) {
                                metrics.recordSuccess(result.getSinkName());
                                log.trace("Record {} succeeded on sink {}", 
                                        result.getRecordId(), result.getSinkName());
                            } else {
                                metrics.recordFailure(result.getSinkName());
                                log.warn("Record {} failed on sink {}: {}",
                                        result.getRecordId(), result.getSinkName(), 
                                        result.getErrorMessage());
                                
                                if (dlq != null) {
                                    dlq.writeFailedRecord(record, result);
                                }
                            }
                        } catch (ExecutionException e) {
                            log.error("Error getting sink result", e);
                        }
                    }
                } catch (TimeoutException e) {
                    log.error("Timeout waiting for sinks to process record {}", record.getId(), e);
                    metrics.recordFailure("UNKNOWN");
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.debug("Fan-out worker interrupted");
        } catch (Exception e) {
            log.error("Error in fan-out worker", e);
        }
    }
    
    public void shutdown(long timeoutSeconds) throws InterruptedException {
        log.info("Shutting down FanOutOrchestrator...");
        
        synchronized (lockObject) {
            running = false;
        }
        
        // Shutdown main executor
        mainExecutor.shutdown();
        if (!mainExecutor.awaitTermination(timeoutSeconds, TimeUnit.SECONDS)) {
            log.warn("Main executor did not terminate gracefully, forcing shutdown");
            mainExecutor.shutdownNow();
        }
        
        // Shutdown scheduled executor
        scheduledExecutor.shutdown();
        if (!scheduledExecutor.awaitTermination(timeoutSeconds, TimeUnit.SECONDS)) {
            scheduledExecutor.shutdownNow();
        }
        
        // Shutdown all sinks
        for (Sink sink : sinks) {
            try {
                sink.shutdown();
            } catch (Exception e) {
                log.warn("Error shutting down sink {}", sink.getName(), e);
            }
        }
        
        // Close DLQ
        if (dlq != null) {
            dlq.close();
        }
        
        // Print final metrics
        log.info("=== FINAL METRICS ===");
        metrics.printStatusReport();
        
        log.info("FanOutOrchestrator shutdown complete");
    }
    
    public void waitForCompletion(long timeoutSeconds) throws InterruptedException {
        mainExecutor.awaitTermination(timeoutSeconds, TimeUnit.SECONDS);
    }
    
    public Metrics getMetrics() {
        return metrics;
    }
}
