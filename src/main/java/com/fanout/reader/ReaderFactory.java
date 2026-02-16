package com.fanout.reader;

import com.fanout.config.EngineConfig;
import com.fanout.reader.impl.CsvSourceReader;
import com.fanout.reader.impl.FixedWidthSourceReader;
import com.fanout.reader.impl.JsonlSourceReader;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ReaderFactory {
    
    public static SourceReader createReader(EngineConfig.SourceConfig sourceConfig) throws Exception {
        log.info("Creating reader for source type: {}", sourceConfig.getType());
        
        String type = sourceConfig.getType().toUpperCase();
        String encoding = sourceConfig.getEncoding();
        
        return switch (type) {
            case "CSV" -> new CsvSourceReader(sourceConfig.getPath(), encoding);
            
            case "JSONL" -> new JsonlSourceReader(sourceConfig.getPath(), encoding);
            
            case "FIXED_WIDTH" -> {
                // TODO: Parse field definitions from schema
                yield new FixedWidthSourceReader(sourceConfig.getPath(), encoding, 
                        java.util.Collections.emptyList());
            }
            
            default -> throw new IllegalArgumentException("Unknown source type: " + type);
        };
    }
}
