package com.fanout.transformer;

import com.fanout.model.Record;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ProtobufTransformer implements Transformer {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * For this implementation, we serialize to a compact JSON format that represents protobuf.
     * In production, you would use actual protobuf definitions and generated code.
     */
    @Override
    public Object transform(Record record) throws TransformationException {
        try {
            // In a real scenario, you'd use generated protobuf code
            // For this mock, we serialize to a byte array representation
            String json = objectMapper.writeValueAsString(record.toMap());
            return json.getBytes();
        } catch (Exception e) {
            throw new TransformationException("Failed to transform record to Protobuf", e);
        }
    }
    
    @Override
    public String getType() {
        return "PROTOBUF";
    }
}
