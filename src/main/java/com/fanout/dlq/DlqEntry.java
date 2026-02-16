package com.fanout.dlq;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DlqEntry {
    
    @JsonProperty("record_id")
    private String recordId;
    
    @JsonProperty("source_data")
    private Map<String, Object> sourceData;
    
    @JsonProperty("sink_name")
    private String sinkName;
    
    @JsonProperty("error_message")
    private String errorMessage;
    
    @JsonProperty("retry_count")
    private int retryCount;
    
    @JsonProperty("timestamp")
    private String timestamp;
}
