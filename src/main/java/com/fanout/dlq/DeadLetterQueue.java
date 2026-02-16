package com.fanout.dlq;

import com.fanout.model.Record;
import com.fanout.sink.Sink;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
public class DeadLetterQueue {
    
    private final String dlqPath;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private BufferedWriter dlqWriter;
    
    public DeadLetterQueue(String dlqPath) throws IOException {
        this.dlqPath = dlqPath;
        initializeDlq();
    }
    
    private void initializeDlq() throws IOException {
        if (dlqPath != null && !dlqPath.isEmpty()) {
            File dlqDir = new File(dlqPath).getParentFile();
            if (dlqDir != null && !dlqDir.exists()) {
                if (!dlqDir.mkdirs()) {
                    log.warn("Failed to create DLQ directory: {}", dlqDir);
                }
            }
            
            this.dlqWriter = new BufferedWriter(new FileWriter(dlqPath, true));
            log.info("DLQ initialized at: {}", dlqPath);
        }
    }
    
    /**
     * Write a failed record to DLQ
     */
    public synchronized void writeFailedRecord(Record record, Sink.SinkResult result) {
        if (dlqWriter == null) {
            log.warn("DLQ not configured, discarding failed record: {}", record.getId());
            return;
        }
        
        try {
            DlqEntry entry = DlqEntry.builder()
                    .recordId(record.getId())
                    .sourceData(record.toMap())
                    .sinkName(result.getSinkName())
                    .errorMessage(result.getErrorMessage())
                    .retryCount(result.getRetryCount())
                    .timestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME))
                    .build();
            
            String jsonEntry = objectMapper.writeValueAsString(entry);
            dlqWriter.write(jsonEntry);
            dlqWriter.newLine();
            dlqWriter.flush();
            
            log.debug("Record {} written to DLQ", record.getId());
        } catch (IOException e) {
            log.error("Failed to write to DLQ", e);
        }
    }
    
    public synchronized void close() {
        if (dlqWriter != null) {
            try {
                dlqWriter.close();
                log.info("DLQ closed");
            } catch (IOException e) {
                log.error("Error closing DLQ writer", e);
            }
        }
    }
}
