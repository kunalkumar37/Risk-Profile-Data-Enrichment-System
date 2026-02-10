package com.riskprofile;

import com.riskprofile.orchestrator.EnrichmentOrchestrator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;


@SpringBootApplication
@Slf4j
public class DataEnrichmentApplication implements CommandLineRunner {
    
    /**
     * Main method - the entry point when you run: java -jar application.jar
     * or when you run from an IDE.
     * 
     * SpringApplication.run() does several things:
     * 1. Creates an ApplicationContext (Spring's dependency injection container)
     * 2. Scans for components (@Service, @Component, etc.)
     * 3. Initializes beans and their dependencies
     * 4. Runs any CommandLineRunner implementations
     * 5. Keeps the application alive (or exits after CommandLineRunner completes)
     * 
     * @param args command line arguments passed to the application
     */
    public static void main(String[] args) {
        log.info("Starting Risk Profile Data Enrichment Application...");
        
        // Run the Spring Boot application
        // This returns an exit code: 0 for success, non-zero for failure
        System.exit(SpringApplication.exit(
                SpringApplication.run(DataEnrichmentApplication.class, args)));
    }
    
    /**
     * This method is called by Spring Boot after all beans are initialized.
     * 
     * It's our hook to run the actual business logic. We get the orchestrator
     * from Spring's container and tell it to run the pipeline.
     * 
     * Any exceptions thrown here will cause the application to exit with a
     * non-zero status code, which is useful for detecting failures in scripts
     * or CI/CD pipelines.
     * 
     * @param args command line arguments (same as passed to main method)
     * @throws Exception if the pipeline encounters a fatal error
     */
    @Override
    public void run(String... args) throws Exception {
        log.info("Application started successfully. Beginning enrichment pipeline...");
        
        try {
            // Get the orchestrator bean from Spring's container
            // Spring automatically injects this because we have an @Autowired
            // constructor in EnrichmentOrchestrator (implicit through @Component)
            EnrichmentOrchestrator orchestrator = enrichmentOrchestrator();
            
            // Validate configuration before starting
            orchestrator.validateConfiguration();
            
            // Run the complete pipeline
            orchestrator.runEnrichmentPipeline();
            
            log.info("Application completed successfully!");
            
        } catch (Exception e) {
            log.error("Application failed with error: {}", e.getMessage(), e);
            // Re-throw to ensure non-zero exit code
            throw e;
        }
    }
    
    /**
     * Creates and configures the EnrichmentOrchestrator bean.
     * 
     * The @Bean annotation tells Spring that this method produces a bean that
     * should be managed by the Spring container. Spring will call this method
     * once, store the result, and provide it wherever an EnrichmentOrchestrator
     * is needed.
     * 
     * Because EnrichmentOrchestrator is marked with @Component and has @Autowired
     * fields, Spring automatically handles creating it. This bean method is
     * actually optional in this case, but it's shown here as an example of how
     * you could configure beans if you needed to.
     * 
     * @return a configured EnrichmentOrchestrator instance
     */
    @Bean
    public EnrichmentOrchestrator enrichmentOrchestrator() {
        // Spring will automatically inject the dependencies into this
        return new EnrichmentOrchestrator();
    }
}
