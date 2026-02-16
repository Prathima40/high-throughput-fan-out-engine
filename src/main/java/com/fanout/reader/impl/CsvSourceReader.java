package com.fanout.reader.impl;

import com.fanout.model.Record;
import com.fanout.reader.SourceReader;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

@Slf4j
public class CsvSourceReader implements SourceReader {
    
    private final String filePath;
    private final String encoding;
    private final AtomicLong recordCount = new AtomicLong(0);
    
    public CsvSourceReader(String filePath, String encoding) {
        this.filePath = filePath;
        this.encoding = encoding;
        log.info("CSV Reader initialized for file: {}", filePath);
    }
    
    @Override
    public void readRecords(Consumer<Record> consumer) throws Exception {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath), encoding))) {
            
            CSVReader reader = new CSVReaderBuilder(br)
                    .withSkipLines(0)
                    .build();
            
            String[] headers = reader.readNext();
            if (headers == null) {
                log.warn("CSV file is empty");
                return;
            }
            
            String[] line;
            while ((line = reader.readNext()) != null) {
                Map<String, Object> data = new HashMap<>();
                
                for (int i = 0; i < headers.length && i < line.length; i++) {
                    data.put(headers[i], line[i]);
                }
                
                Record record = Record.fromMap(data);
                consumer.accept(record);
                recordCount.incrementAndGet();
                
                if (recordCount.get() % 10000 == 0) {
                    log.debug("Read {} records from CSV", recordCount.get());
                }
            }
            
            log.info("CSV reading completed. Total records: {}", recordCount.get());
        } catch (Exception e) {
            log.error("Error reading CSV file", e);
            throw e;
        }
    }
    
    @Override
    public long getRecordCount() {
        return recordCount.get();
    }
    
    @Override
    public String getSourceType() {
        return "CSV";
    }
    
    @Override
    public void close() {
        log.info("CSV reader closed");
    }
}
