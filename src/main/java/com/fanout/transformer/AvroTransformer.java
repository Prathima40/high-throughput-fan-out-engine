package com.fanout.transformer;

import com.fanout.model.Record;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.DatumWriter;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificDatumWriter;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class AvroTransformer implements Transformer {
    
    private final Schema schema;
    
    public AvroTransformer(String schemaJson) throws TransformationException {
        try {
            this.schema = new Schema.Parser().parse(schemaJson);
        } catch (Exception e) {
            throw new TransformationException("Failed to parse Avro schema", e);
        }
    }
    
    public AvroTransformer() {
        // Create a dynamic schema that can handle any fields
        List<Schema.Field> fields = new ArrayList<>();
        fields.add(new Schema.Field("id", Schema.create(Schema.Type.STRING), "Record ID", null));
        fields.add(new Schema.Field("timestamp", Schema.create(Schema.Type.LONG), "Timestamp", null));
        fields.add(new Schema.Field("data", Schema.create(Schema.Type.STRING), "Data", null));
        
        this.schema = Schema.createRecord("Record", "Fanout Record", "com.fanout", false, fields);
    }
    
    @Override
    public Object transform(Record record) throws TransformationException {
        try {
            GenericRecord avroRecord = new GenericData.Record(schema);
            
            // Set the fixed fields
            avroRecord.put("id", record.getId());
            avroRecord.put("timestamp", record.getTimestamp());
            
            // Serialize the entire data map as JSON
            com.fasterxml.jackson.databind.ObjectMapper mapper = 
                new com.fasterxml.jackson.databind.ObjectMapper();
            String dataJson = mapper.writeValueAsString(record.getData());
            avroRecord.put("data", dataJson);
            
            // Serialize to bytes
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(outputStream, null);
            DatumWriter<GenericRecord> writer = new SpecificDatumWriter<>(schema);
            writer.write(avroRecord, encoder);
            encoder.flush();
            
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new TransformationException("Failed to transform record to Avro", e);
        }
    }
    
    @Override
    public String getType() {
        return "AVRO";
    }
}
