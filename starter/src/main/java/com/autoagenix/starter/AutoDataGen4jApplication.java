package com.autoagenix.starter;

import org.hibernate.dialect.H2Dialect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import java.nio.file.Files;
import java.nio.file.Paths;


@SpringBootApplication
public class AutoDataGen4jApplication {

	public static void main(String[] args) {
		SpringApplication.run(AutoDataGen4jApplication.class, args);
	}

	@Bean
	CommandLineRunner generateData(
			@Value("${gemini.api.key}") String apiKey,
			@Value("${gemini.model.name}") String modelName,
			Environment environment
	) {
		return args -> {
			// Check if data.sql already exists to avoid re-generating on every run
			if (Files.exists(Paths.get("src/main/resources/data.sql"))) {
				System.out.println("data.sql already exists. Skipping generation.");
				return;
			}



			GeminiDataGenerator generator = new GeminiDataGenerator(apiKey, modelName, H2Dialect.class,environment);
			generator.generateAndWrite(
					"com.autoagenix.starter.Entity",
					5, // Generate 5 records per table
					Paths.get("src/main/resources/data.sql")
			);
		};
	}

}
