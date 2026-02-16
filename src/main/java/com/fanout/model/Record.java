package com.fanout.model;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Record implements Serializable {
    
    @JsonProperty("id")
    private String id = UUID.randomUUID().toString();
    
    @JsonProperty("timestamp")
    private long timestamp = System.currentTimeMillis();
    
    private Map<String, Object> data = new HashMap<>();
    
    @JsonAnySetter
    public void add(String key, Object value) {
        this.data.put(key, value);
    }
    
    public Object get(String key) {
        return this.data.get(key);
    }
    
    public void put(String key, Object value) {
        this.data.put(key, value);
    }
    
    public static Record fromMap(Map<String, Object> map) {
        Record record = new Record();
        record.setData(new HashMap<>(map));
        return record;
    }
    
    public Map<String, Object> toMap() {
        Map<String, Object> result = new HashMap<>();
        result.put("id", this.id);
        result.put("timestamp", this.timestamp);
        result.putAll(this.data);
        return result;
    }
}
