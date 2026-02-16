package com.fanout.transformer;

import com.fanout.model.Record;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class XmlTransformer implements Transformer {
    
    private final XmlMapper xmlMapper = new XmlMapper();
    
    @Override
    public Object transform(Record record) throws TransformationException {
        try {
            return xmlMapper.writeValueAsString(record.toMap());
        } catch (Exception e) {
            throw new TransformationException("Failed to transform record to XML", e);
        }
    }
    
    @Override
    public String getType() {
        return "XML";
    }
}
