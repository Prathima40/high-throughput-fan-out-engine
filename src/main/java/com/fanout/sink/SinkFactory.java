package com.fanout.sink;

import com.fanout.config.EngineConfig;
import com.fanout.sink.impl.*;
import com.fanout.transformer.TransformerFactory;
import com.fanout.transformer.Transformer;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SinkFactory {
    
    public static Sink createSink(EngineConfig.SinkConfig sinkConfig) throws Exception {
        log.info("Creating sink: {} of type {}", sinkConfig.getName(), sinkConfig.getType());
        
        String type = sinkConfig.getType().toUpperCase();
        Transformer transformer = TransformerFactory.createTransformer(getTransformerType(type));
        
        return switch (type) {
            case "REST_API" -> new RestApiSink(
                    sinkConfig.getName(),
                    sinkConfig.getRateLimit(),
                    sinkConfig.getMaxRetries(),
                    transformer,
                    sinkConfig.getEndpoint()
            );
            
            case "GRPC" -> new GrpcSink(
                    sinkConfig.getName(),
                    sinkConfig.getRateLimit(),
                    sinkConfig.getMaxRetries(),
                    transformer,
                    sinkConfig.getEndpoint()
            );
            
            case "MESSAGE_QUEUE" -> new MessageQueueSink(
                    sinkConfig.getName(),
                    sinkConfig.getRateLimit(),
                    sinkConfig.getMaxRetries(),
                    transformer,
                    sinkConfig.getEndpoint()
            );
            
            case "WIDE_COLUMN_DB" -> new WideColumnDbSink(
                    sinkConfig.getName(),
                    sinkConfig.getRateLimit(),
                    sinkConfig.getMaxRetries(),
                    transformer,
                    sinkConfig.getEndpoint(),
                    sinkConfig.getProperties().getOrDefault("table", "records")
            );
            
            default -> throw new IllegalArgumentException("Unknown sink type: " + type);
        };
    }
    
    private static String getTransformerType(String sinkType) {
        return switch (sinkType) {
            case "REST_API" -> "JSON";
            case "GRPC" -> "PROTOBUF";
            case "MESSAGE_QUEUE" -> "XML";
            case "WIDE_COLUMN_DB" -> "AVRO";
            default -> "JSON";
        };
    }
}
