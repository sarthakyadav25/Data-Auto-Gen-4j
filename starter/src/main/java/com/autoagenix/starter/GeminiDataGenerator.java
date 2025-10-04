package com.autoagenix.starter;

import com.google.genai.Client;
import org.springframework.core.env.Environment;
import com.google.genai.types.GenerateContentResponse;
import jakarta.persistence.Entity;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.dialect.Dialect;
import org.reflections.Reflections;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class GeminiDataGenerator {

    private final Client geminiModel;
    private final Class<? extends Dialect> dialectClass;
    private String modelName;
    private Environment environment;

    public GeminiDataGenerator(String apiKey, String modelName, Class<? extends Dialect> dialectClass, Environment environment) {
        Client client = new Client();
        this.geminiModel = client;
        this.dialectClass = dialectClass;
        this.modelName = modelName;
        this.environment = environment;
    }

    /**
     * Main orchestration method.
     * @param entityPackage The package to scan for JPA entities.
     * @param recordsPerTable The number of dummy records to generate for each table.
     * @param outputPath The file path to write the generated data.sql to.
     * @throws IOException If writing to the file fails.
     */
    public void generateAndWrite(String entityPackage, int recordsPerTable, Path outputPath) throws IOException {
        System.out.println("Step 1: Extracting DDL from entities in package: " + entityPackage);
        String ddl = extractSchemaDdl(entityPackage);
        System.out.println("--- DDL Extracted Successfully ---");
        // System.out.println(ddl); // Uncomment for debugging

        System.out.println("Step 2: Building prompt for Gemini...");
        String prompt = buildPrompt(ddl, recordsPerTable);
        // System.out.println(prompt); // Uncomment for debugging

        System.out.println("Step 3: Invoking Gemini API to generate SQL INSERTs...");
        String sqlInserts = invokeGemini(prompt);
        System.out.println("--- SQL Inserts Received ---");
        // System.out.println(sqlInserts); // Uncomment for debugging

        System.out.println("Step 4: Writing generated SQL to " + outputPath);
        writeSqlToFile(sqlInserts, outputPath);
        System.out.println("--- data.sql file written successfully! ---");
    }

    private String extractSchemaDdl(String entityPackage) {
        Map<String, Object> settings = new HashMap<>();
        settings.put("hibernate.dialect", dialectClass.getName());

        String url = environment.getProperty("spring.datasource.url");
        if (url!= null) {
            settings.put("hibernate.connection.url", url);
        }
        String username = environment.getProperty("spring.datasource.username");
        if (username!= null) {
            settings.put("hibernate.connection.username", username);
        }
        String password = environment.getProperty("spring.datasource.password");
        if (password!= null) {
            settings.put("hibernate.connection.password", password);
        }
        String driverClass = environment.getProperty("spring.datasource.driver-class-name");
        if (driverClass!= null) {
            settings.put("hibernate.connection.driver_class", driverClass);
        }

        StandardServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                .applySettings(settings)
                .build();

        // --- THIS IS THE KEY CHANGE ---
        // Use a try-finally block to ensure the registry is destroyed after use.
        try {
            MetadataSources metadataSources = new MetadataSources(serviceRegistry);

            Reflections reflections = new Reflections(entityPackage);
            Set<Class<?>> entityClasses = reflections.getTypesAnnotatedWith(Entity.class);
            if (entityClasses.isEmpty()) {
                throw new IllegalStateException("No @Entity classes found in package: " + entityPackage);
            }
            entityClasses.forEach(metadataSources::addAnnotatedClass);

            Metadata metadata = metadataSources.buildMetadata();

            // The DDL is extracted here, while the serviceRegistry is still active.
            return DdlExtractor.extractDdlString(metadata);
        } finally {
            // The registry is destroyed here, after the DDL has been extracted.
            StandardServiceRegistryBuilder.destroy(serviceRegistry);
        }
    }

    private String buildPrompt(String ddl, int recordsPerTable) {
        // Using the master prompt template from Section 3.2
        return String.format("""
            You are an expert %s database administrator and a specialist in generating high-quality, realistic test data.
            
            Here is the complete database schema for which you must generate data. The schema defines all tables, columns, data types, and relationships.
            ---SCHEMA---
            %s
            ---END SCHEMA---
            
            Your task is to generate %d realistic and varied sample records for each table defined in the schema. The data should be plausible for a typical application in its domain.
            
            Crucially, you MUST ensure that all foreign key constraints are satisfied. When inserting data into a table with a foreign key, the value for the foreign key column must be a primary key value that you have already generated for the referenced table. For example, if an 'orders' table has a 'customer_id' column that references the 'customers' table, the 'customer_id' values in the generated 'orders' inserts MUST correspond to 'id' values from the generated 'customers' inserts.
            
            Generate ONLY the raw SQL INSERT statements. Do not include any explanatory text, introductory sentences, comments, markdown formatting, or any other text before or after the SQL code. The entire output must be a pure, executable SQL script.
            
            For example, if the schema was:
            CREATE TABLE users (id SERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL);
            And the request was for 2 records, your output should look exactly like this:
            INSERT INTO users (id, name) VALUES (1, 'Alice');
            INSERT INTO users (id, name) VALUES (2, 'Bob');
            """, dialectClass.getSimpleName().replace("Dialect", ""), ddl, recordsPerTable);
    }

    private String invokeGemini(String prompt) {
        try {
            GenerateContentResponse response = this.geminiModel.models.generateContent(modelName,prompt,null);
            return response.text();
        } catch (Exception e) {
            throw new RuntimeException("Failed to invoke Gemini API", e);
        }
    }

    private void writeSqlToFile(String sql, Path outputPath) throws IOException {
        if (sql == null || sql.isBlank()) {
            System.err.println("Warning: Gemini returned an empty response. No data.sql file will be written.");
            return;
        }
        Files.writeString(outputPath, sql);
    }
}