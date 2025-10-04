package com.autoagenix.starter;

import org.hibernate.boot.Metadata;
import org.hibernate.tool.hbm2ddl.SchemaExport;
import org.hibernate.tool.schema.TargetType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;

public class DdlExtractor {

    public static String extractDdlString(Metadata metadata) {
        Path tempFile = null;
        try {
            // 1. Create a temporary file to hold the DDL script.
            tempFile = Files.createTempFile("schema-", ".sql");

            SchemaExport schemaExport = new SchemaExport();
            schemaExport.setDelimiter(";");
            schemaExport.setFormat(true);

            // 2. Tell Hibernate to write the DDL script to our temporary file.
            schemaExport.setOutputFile(tempFile.toAbsolutePath().toString());

            EnumSet<TargetType> targetTypes = EnumSet.of(TargetType.SCRIPT);

            // 3. Execute the schema creation. Output now goes to the temp file.
            schemaExport.create(targetTypes, metadata);

            // 4. Read the content of the temporary file into a string.
            return Files.readString(tempFile);

        } catch (IOException e) {
            throw new RuntimeException("Failed to extract DDL to temporary file", e);
        } finally {
            // 5. Clean up by deleting the temporary file.
            if (tempFile!= null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    // Log this error but don't re-throw, as the main goal (getting the DDL) might have succeeded.
                    System.err.println("Failed to delete temporary DDL file: " + tempFile.toAbsolutePath());
                }
            }
        }
    }
}