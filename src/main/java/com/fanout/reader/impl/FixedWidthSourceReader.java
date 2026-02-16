package com.fanout.reader.impl;

import com.fanout.model.Record;
import com.fanout.reader.SourceReader;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

@Slf4j
public class FixedWidthSourceReader implements SourceReader {
    
    private final String filePath;
    private final String encoding;
    private final List<FieldDefinition> fieldDefinitions;
    private final AtomicLong recordCount = new AtomicLong(0);
    
    public FixedWidthSourceReader(String filePath, String encoding, List<FieldDefinition> fieldDefinitions) {
        this.filePath = filePath;
        this.encoding = encoding;
        this.fieldDefinitions = fieldDefinitions;
        log.info("Fixed-Width Reader initialized for file: {} with {} fields", 
                filePath, fieldDefinitions.size());
    }
    
    @Override
    public void readRecords(Consumer<Record> consumer) throws Exception {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath), encoding))) {
            
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                
                try {
                    Map<String, Object> data = parseFixedWidthLine(line);
                    Record record = Record.fromMap(data);
                    consumer.accept(record);
                    recordCount.incrementAndGet();
                    
                    if (recordCount.get() % 10000 == 0) {
                        log.debug("Read {} records from fixed-width file", recordCount.get());
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse fixed-width line: {}", 
                            line.substring(0, Math.min(100, line.length())), e);
                }
            }
            
            log.info("Fixed-width reading completed. Total records: {}", recordCount.get());
        } catch (Exception e) {
            log.error("Error reading fixed-width file", e);
            throw e;
        }
    }
    
    private Map<String, Object> parseFixedWidthLine(String line) {
        Map<String, Object> data = new HashMap<>();
        
        for (FieldDefinition field : fieldDefinitions) {
            try {
                int endIndex = Math.min(field.getStartIndex() + field.getLength(), line.length());
                String value = line.substring(field.getStartIndex(), endIndex).trim();
                
                Object parsedValue = parseFieldValue(value, field.getType());
                data.put(field.getName(), parsedValue);
            } catch (Exception e) {
                log.warn("Failed to parse field {} from fixed-width line", field.getName());
                data.put(field.getName(), null);
            }
        }
        
        return data;
    }
    
    private Object parseFieldValue(String value, String type) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        
        return switch (type.toUpperCase()) {
            case "INT", "INTEGER" -> Integer.parseInt(value);
            case "LONG" -> Long.parseLong(value);
            case "DOUBLE", "FLOAT" -> Double.parseDouble(value);
            case "BOOLEAN" -> Boolean.parseBoolean(value);
            default -> value;
        };
    }
    
    @Override
    public long getRecordCount() {
        return recordCount.get();
    }
    
    @Override
    public String getSourceType() {
        return "FIXED_WIDTH";
    }
    
    @Override
    public void close() {
        log.info("Fixed-width reader closed");
    }
    
    public static class FieldDefinition {
        private final String name;
        private final int startIndex;
        private final int length;
        private final String type;
        
        public FieldDefinition(String name, int startIndex, int length, String type) {
            this.name = name;
            this.startIndex = startIndex;
            this.length = length;
            this.type = type;
        }
        
        public String getName() { return name; }
        public int getStartIndex() { return startIndex; }
        public int getLength() { return length; }
        public String getType() { return type; }
    }
}
