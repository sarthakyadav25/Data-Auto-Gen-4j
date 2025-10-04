package com.autoagenix.starter;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gemini.datagen")
@Data
public class GeminiDataGenProperties {
    private boolean enabled = false;
    private String apiKey;
    private String modelName = "gemini-1.5-flash";
    private String entityPackage;
    private int recordsPerTable = 5;
    private String dialect;
    private String outputPath = "src/main/resources/data.sql";
    private boolean overwrite = false;

    // Standard getters and setters for all fields...
}