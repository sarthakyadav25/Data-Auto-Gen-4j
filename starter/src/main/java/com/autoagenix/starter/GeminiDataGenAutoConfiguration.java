package com.autoagenix.starter;

// In GeminiDataGenAutoConfiguration.java

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean; // Make sure @Bean is imported
import org.springframework.core.env.ConfigurableEnvironment; // Import this
import org.hibernate.dialect.Dialect;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@AutoConfiguration
@EnableConfigurationProperties(GeminiDataGenProperties.class)
public class GeminiDataGenAutoConfiguration {

    @Bean
    public ApplicationListener<ApplicationEnvironmentPreparedEvent> geminiDataGenListener(GeminiDataGenProperties properties) {
        return event -> {
            if (!properties.isEnabled()) {
                System.out.println("GeminiDataGenerator: Disabled via properties.");
                return;
            }

            Path outputPath = Paths.get(properties.getOutputPath());
            if (Files.exists(outputPath) &&!properties.isOverwrite()) {
                System.out.println("GeminiDataGenerator: Output file " + outputPath + " already exists and overwrite is false. Skipping.");
                return;
            }

            try {
                System.out.println("GeminiDataGenerator: Starting data generation...");

                // Get the environment to access all properties
                ConfigurableEnvironment environment = event.getEnvironment();

                @SuppressWarnings("unchecked")
                Class<? extends Dialect> dialectClass = (Class<? extends Dialect>) Class.forName(properties.getDialect());

                // Pass the environment to the generator's constructor
                GeminiDataGenerator generator = new GeminiDataGenerator(
                        properties.getApiKey(),
                        properties.getModelName(),
                        dialectClass,
                        environment // Pass the environment
                );

                generator.generateAndWrite(
                        properties.getEntityPackage(),
                        properties.getRecordsPerTable(),
                        outputPath
                );
                System.out.println("GeminiDataGenerator: Finished successfully.");
            } catch (Exception e) {
                System.err.println("GeminiDataGenerator: CRITICAL - Failed to generate data.sql. Halting application startup.");
                throw new RuntimeException("Failed to generate initial test data due to an error in the GeminiDataGenerator.", e);
            }
        };
    }
}
