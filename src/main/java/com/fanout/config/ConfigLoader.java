package com.fanout.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;

@Slf4j
public class ConfigLoader {
    
    private static final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
    private static final ObjectMapper jsonMapper = new ObjectMapper();
    
    public static EngineConfig loadConfig(String configPath) throws Exception {
        log.info("Loading configuration from: {}", configPath);
        
        File configFile = new File(configPath);
        if (!configFile.exists()) {
            throw new IllegalArgumentException("Configuration file not found: " + configPath);
        }
        
        EngineConfig config;
        if (configPath.endsWith(".yaml") || configPath.endsWith(".yml")) {
            config = yamlMapper.readValue(configFile, EngineConfig.class);
        } else if (configPath.endsWith(".json")) {
            config = jsonMapper.readValue(configFile, EngineConfig.class);
        } else {
            throw new IllegalArgumentException("Unsupported configuration file format. Use .yaml or .json");
        }
        
        validateConfig(config);
        log.info("Configuration loaded successfully");
        return config;
    }
    
    private static void validateConfig(EngineConfig config) {
        if (config.getSource() == null) {
            throw new IllegalArgumentException("Source configuration is required");
        }
        
        if (config.getSinks() == null || config.getSinks().isEmpty()) {
            throw new IllegalArgumentException("At least one sink must be configured");
        }
        
        // Validate source path exists
        if (!Files.exists(Paths.get(config.getSource().getPath()))) {
            throw new IllegalArgumentException("Source file not found: " + config.getSource().getPath());
        }
        
        // Validate sink names are unique
        long uniqueNames = config.getSinks().stream()
                .map(EngineConfig.SinkConfig::getName)
                .distinct()
                .count();
        
        if (uniqueNames != config.getSinks().size()) {
            throw new IllegalArgumentException("Sink names must be unique");
        }
        
        log.info("Configuration validation passed");
    }
}
