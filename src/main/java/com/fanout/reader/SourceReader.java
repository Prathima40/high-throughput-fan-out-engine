package com.fanout.reader;

import com.fanout.model.Record;

import java.util.function.Consumer;

/**
 * Interface for reading records from various source formats.
 */
public interface SourceReader extends AutoCloseable {
    
    /**
     * Read records from the source and pass them to the consumer.
     * This method streams records to avoid loading the entire file into memory.
     * 
     * @param consumer Function to process each record
     * @throws Exception if reading fails
     */
    void readRecords(Consumer<Record> consumer) throws Exception;
    
    /**
     * Get the total number of records read so far.
     */
    long getRecordCount();
    
    String getSourceType();
    
    @Override
    void close();
}
