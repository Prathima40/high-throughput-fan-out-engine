package com.fanout.transformer;

import com.fanout.model.Record;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class JsonTransformer implements Transformer {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    public Object transform(Record record) throws TransformationException {
        try {
            return objectMapper.writeValueAsString(record.toMap());
        } catch (Exception e) {
            throw new TransformationException("Failed to transform record to JSON", e);
        }
    }
    
    @Override
    public String getType() {
        return "JSON";
    }
}
