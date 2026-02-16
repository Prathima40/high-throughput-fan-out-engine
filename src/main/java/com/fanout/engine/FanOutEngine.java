package com.fanout.engine;

import com.fanout.config.ConfigLoader;
import com.fanout.config.EngineConfig;
import lombok.extern.slf4j.Slf4j;

/**
 * Main entry point for the High-Throughput Fan-Out Engine.
 */
@Slf4j
public class FanOutEngine {
    
    public static void main(String[] args) {
        try {
            // Get config file path
            String configPath = args.length > 0 ? args[0] : "config.yaml";
            
            log.info("Starting High-Throughput Fan-Out Engine");
            log.info("Config path: {}", configPath);
            
            // Load configuration
            EngineConfig config = ConfigLoader.loadConfig(configPath);
            
            // Create and start orchestrator
            FanOutOrchestrator orchestrator = new FanOutOrchestrator(config);
            orchestrator.start();
            
            // Wait for completion
            orchestrator.waitForCompletion(Integer.MAX_VALUE);
            
            // Graceful shutdown
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    orchestrator.shutdown(60);
                } catch (InterruptedException e) {
                    log.error("Error during shutdown", e);
                    Thread.currentThread().interrupt();
                }
            }));
            
        } catch (Exception e) {
            log.error("Fatal error in FanOutEngine", e);
            System.exit(1);
        }
    }
}
