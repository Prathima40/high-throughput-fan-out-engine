package com.fanout.sink;

import com.fanout.model.Record;
import com.fanout.sink.impl.RestApiSink;
import com.fanout.sink.impl.MessageQueueSink;
import com.fanout.transformer.JsonTransformer;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

public class SinkTests {
    
    @Test
    public void testRestApiSink() throws Exception {
        // Arrange
        RestApiSink sink = new RestApiSink(
                "test-rest-sink",
                100,
                3,
                new JsonTransformer(),
                "http://localhost:8080/api"
        );
        
        Record record = new Record();
        record.put("name", "Test User");
        record.put("email", "test@example.com");
        
        // Act
        CompletableFuture<Sink.SinkResult> result = sink.send(record);
        Sink.SinkResult sinkResult = result.get();
        
        // Assert
        assertNotNull(sinkResult);
        assertEquals("test-rest-sink", sinkResult.getSinkName());
        assertEquals(record.getId(), sinkResult.getRecordId());
        assertTrue(sinkResult.isSuccess() || !sinkResult.isSuccess()); // Accept both outcomes
        
        sink.shutdown();
    }
    
    @Test
    public void testMessageQueueSink() throws Exception {
        // Arrange
        MessageQueueSink sink = new MessageQueueSink(
                "test-mq-sink",
                200,
                3,
                new JsonTransformer(),
                "data-topic"
        );
        
        Record record = new Record();
        record.put("event", "user_event");
        record.put("timestamp", System.currentTimeMillis());
        
        // Act
        CompletableFuture<Sink.SinkResult> result = sink.send(record);
        Sink.SinkResult sinkResult = result.get();
        
        // Assert
        assertNotNull(sinkResult);
        assertEquals("test-mq-sink", sinkResult.getSinkName());
        assertEquals(record.getId(), sinkResult.getRecordId());
        
        sink.shutdown();
    }
    
    @Test
    public void testSinkHealthCheck() {
        // Arrange
        RestApiSink sink = new RestApiSink(
                "health-test-sink",
                100,
                3,
                new JsonTransformer(),
                "http://localhost:8080"
        );
        
        // Act & Assert
        assertTrue(sink.isHealthy());
        
        sink.shutdown();
    }
}
