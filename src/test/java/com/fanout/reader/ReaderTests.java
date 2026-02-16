package com.fanout.reader;

import com.fanout.model.Record;
import com.fanout.reader.impl.JsonlSourceReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ReaderTests {
    
    @Test
    public void testJsonlReader(@TempDir Path tempDir) throws Exception {
        // Arrange
        Path testFile = tempDir.resolve("test.jsonl");
        try (PrintWriter writer = new PrintWriter(testFile.toFile())) {
            writer.println("{\"name\": \"John\", \"age\": 30}");
            writer.println("{\"name\": \"Jane\", \"age\": 25}");
            writer.println("{\"name\": \"Bob\", \"age\": 35}");
        }
        
        JsonlSourceReader reader = new JsonlSourceReader(testFile.toString(), "UTF-8");
        List<Record> records = new ArrayList<>();
        
        // Act
        reader.readRecords(records::add);
        
        // Assert
        assertEquals(3, records.size());
        assertEquals("John", records.get(0).get("name"));
        assertEquals(30, records.get(0).get("age"));
        assertEquals("Jane", records.get(1).get("name"));
        assertEquals("Bob", records.get(2).get("name"));
        
        reader.close();
    }
    
    @Test
    public void testJsonlReaderEmptyFile(@TempDir Path tempDir) throws Exception {
        // Arrange
        Path testFile = tempDir.resolve("empty.jsonl");
        testFile.toFile().createNewFile();
        
        JsonlSourceReader reader = new JsonlSourceReader(testFile.toString(), "UTF-8");
        List<Record> records = new ArrayList<>();
        
        // Act
        reader.readRecords(records::add);
        
        // Assert
        assertEquals(0, records.size());
        reader.close();
    }
    
    @Test
    public void testJsonlReaderWithInvalidLines(@TempDir Path tempDir) throws Exception {
        // Arrange
        Path testFile = tempDir.resolve("malformed.jsonl");
        try (PrintWriter writer = new PrintWriter(testFile.toFile())) {
            writer.println("{\"name\": \"John\"}");
            writer.println("invalid json line");
            writer.println("{\"name\": \"Jane\"}");
        }
        
        JsonlSourceReader reader = new JsonlSourceReader(testFile.toString(), "UTF-8");
        List<Record> records = new ArrayList<>();
        
        // Act
        reader.readRecords(records::add);
        
        // Assert
        assertEquals(2, records.size()); // Should skip invalid line
        assertEquals("John", records.get(0).get("name"));
        assertEquals("Jane", records.get(1).get("name"));
        
        reader.close();
    }
}
