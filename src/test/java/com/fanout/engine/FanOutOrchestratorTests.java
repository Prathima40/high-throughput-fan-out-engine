package com.fanout.engine;

import com.fanout.config.EngineConfig;
import com.fanout.model.Record;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class FanOutOrchestratorTests {
    
    @Test
    public void testOrchestratorInitialization() throws Exception {
        // Arrange
        EngineConfig config = createTestConfig();
        
        // Act
        FanOutOrchestrator orchestrator = new FanOutOrchestrator(config);
        
        // Assert
        assertNotNull(orchestrator);
        assertNotNull(orchestrator.getMetrics());
        
        orchestrator.shutdown(10);
    }
    
    @Test
    public void testOrchestratorWithSampleData(@TempDir Path tempDir) throws Exception {
        // Arrange
        EngineConfig config = createTestConfigWithPath(tempDir);
        Path csvFile = tempDir.resolve("test.csv");
        createSampleCsvFile(csvFile, 100);
        
        FanOutOrchestrator orchestrator = new FanOutOrchestrator(config);
        
        // Act
        orchestrator.start();
        Thread.sleep(5000); // Let it process
        orchestrator.shutdown(15);
        
        // Assert
        assertTrue(orchestrator.getMetrics().getTotalRecordsProcessed() > 0);
    }
    
    private EngineConfig createTestConfig() {
        return createTestConfigWithPath(null);
    }
    
    private EngineConfig createTestConfigWithPath(Path tempDir) {
        String csvPath = tempDir != null ? 
                tempDir.resolve("test.csv").toString() : "data/sample_data.csv";
        
        EngineConfig.SourceConfig sourceConfig = EngineConfig.SourceConfig.builder()
                .type("CSV")
                .path(csvPath)
                .batchSize(100)
                .encoding("UTF-8")
                .build();
        
        EngineConfig.SinkConfig sinkConfig = EngineConfig.SinkConfig.builder()
                .name("rest_sink")
                .type("REST_API")
                .endpoint("http://localhost:8080")
                .rateLimit(100)
                .maxRetries(3)
                .timeoutMs(5000)
                .bufferSize(1000)
                .properties(new java.util.HashMap<>())
                .build();
        
        EngineConfig.EngineProperties engineProps = EngineConfig.EngineProperties.builder()
                .threadPoolSize(4)
                .useVirtualThreads(false)
                .queueSize(5000)
                .enableDlq(true)
                .dlqPath(tempDir != null ? tempDir.resolve("dlq.jsonl").toString() : "dlq.jsonl")
                .build();
        
        EngineConfig.MonitoringConfig monConfig = EngineConfig.MonitoringConfig.builder()
                .statusIntervalSeconds(10)
                .enableMetrics(true)
                .logLevel("INFO")
                .build();
        
        return EngineConfig.builder()
                .source(sourceConfig)
                .sinks(List.of(sinkConfig))
                .engine(engineProps)
                .monitoring(monConfig)
                .build();
    }
    
    private void createSampleCsvFile(Path path, int recordCount) throws Exception {
        Files.createDirectories(path.getParent());
        
        try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(path))) {
            writer.println("id,name,email,age");
            for (int i = 0; i < recordCount; i++) {
                writer.printf("%d,User%d,user%d@example.com,%d%n", 
                        i, i, i, 20 + (i % 40));
            }
        }
    }
}
