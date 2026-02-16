package com.fanout.reader.impl;

import com.fanout.model.Record;
import com.fanout.reader.SourceReader;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

@Slf4j
public class JsonlSourceReader implements SourceReader {
    
    private final String filePath;
    private final String encoding;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AtomicLong recordCount = new AtomicLong(0);
    
    public JsonlSourceReader(String filePath, String encoding) {
        this.filePath = filePath;
        this.encoding = encoding;
        log.info("JSONL Reader initialized for file: {}", filePath);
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
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = objectMapper.readValue(line, Map.class);
                    Record record = Record.fromMap(data);
                    consumer.accept(record);
                    recordCount.incrementAndGet();
                    
                    if (recordCount.get() % 10000 == 0) {
                        log.debug("Read {} records from JSONL", recordCount.get());
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse JSONL line: {}", line.substring(0, Math.min(100, line.length())), e);
                }
            }
            
            log.info("JSONL reading completed. Total records: {}", recordCount.get());
        } catch (Exception e) {
            log.error("Error reading JSONL file", e);
            throw e;
        }
    }
    
    @Override
    public long getRecordCount() {
        return recordCount.get();
    }
    
    @Override
    public String getSourceType() {
        return "JSONL";
    }
    
    @Override
    public void close() {
        log.info("JSONL reader closed");
    }
}
