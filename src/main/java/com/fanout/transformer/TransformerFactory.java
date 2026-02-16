package com.fanout.transformer;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TransformerFactory {
    
    public static Transformer createTransformer(String type) throws Transformer.TransformationException {
        log.debug("Creating transformer of type: {}", type);
        
        return switch (type.toUpperCase()) {
            case "JSON" -> new JsonTransformer();
            case "XML" -> new XmlTransformer();
            case "PROTOBUF", "PROTO" -> new ProtobufTransformer();
            case "AVRO" -> new AvroTransformer();
            default -> throw new Transformer.TransformationException("Unknown transformer type: " + type);
        };
    }
    
    public static Transformer createAvroTransformer(String schemaJson) throws Transformer.TransformationException {
        return new AvroTransformer(schemaJson);
    }
}
