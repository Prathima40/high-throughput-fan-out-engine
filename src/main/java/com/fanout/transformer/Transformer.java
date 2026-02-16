package com.fanout.transformer;

import com.fanout.model.Record;

public interface Transformer {
    
    /**
     * Transform a record into the format expected by the sink.
     * @param record The source record
     * @return Transformed record (could be String, byte[], or Object)
     */
    Object transform(Record record) throws TransformationException;
    
    /**
     * Get the type of transformation (e.g., JSON, PROTOBUF, XML, AVRO)
     */
    String getType();
    
    class TransformationException extends Exception {
        public TransformationException(String message) {
            super(message);
        }
        
        public TransformationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
