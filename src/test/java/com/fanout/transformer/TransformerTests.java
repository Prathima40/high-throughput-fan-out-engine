package com.fanout.transformer;

import com.fanout.model.Record;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TransformerTests {
    
    @Test
    public void testJsonTransformer() throws Transformer.TransformationException {
        // Arrange
        JsonTransformer transformer = new JsonTransformer();
        Record record = new Record();
        record.put("name", "John Doe");
        record.put("age", 30);
        record.put("email", "john@example.com");
        
        // Act
        Object result = transformer.transform(record);
        
        // Assert
        assertNotNull(result);
        assertTrue(result instanceof String);
        String json = (String) result;
        assertTrue(json.contains("\"name\""));
        assertTrue(json.contains("\"age\""));
        assertTrue(json.contains("John Doe"));
    }
    
    @Test
    public void testXmlTransformer() throws Transformer.TransformationException {
        // Arrange
        XmlTransformer transformer = new XmlTransformer();
        Record record = new Record();
        record.put("name", "Jane Smith");
        record.put("age", 25);
        
        // Act
        Object result = transformer.transform(record);
        
        // Assert
        assertNotNull(result);
        assertTrue(result instanceof String);
        String xml = (String) result;
        assertTrue(xml.contains("name") || xml.contains("<Map>"));
    }
    
    @Test
    public void testProtobufTransformer() throws Transformer.TransformationException {
        // Arrange
        ProtobufTransformer transformer = new ProtobufTransformer();
        Record record = new Record();
        record.put("name", "Bob Johnson");
        record.put("status", "active");
        
        // Act
        Object result = transformer.transform(record);
        
        // Assert
        assertNotNull(result);
        assertTrue(result instanceof byte[]);
        byte[] bytes = (byte[]) result;
        assertTrue(bytes.length > 0);
    }
    
    @Test
    public void testTransformerFactory() throws Transformer.TransformationException {
        // Test JSON
        Transformer jsonTransformer = TransformerFactory.createTransformer("JSON");
        assertEquals("JSON", jsonTransformer.getType());
        
        // Test XML
        Transformer xmlTransformer = TransformerFactory.createTransformer("XML");
        assertEquals("XML", xmlTransformer.getType());
        
        // Test PROTOBUF
        Transformer protoTransformer = TransformerFactory.createTransformer("PROTOBUF");
        assertEquals("PROTOBUF", protoTransformer.getType());
    }
    
    @Test
    public void testInvalidTransformer() {
        assertThrows(Transformer.TransformationException.class, 
            () -> TransformerFactory.createTransformer("UNKNOWN"));
    }
}
