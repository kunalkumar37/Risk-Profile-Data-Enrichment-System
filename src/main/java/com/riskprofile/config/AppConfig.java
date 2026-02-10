package com.riskprofile.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;


@Configuration
@ConfigurationProperties(prefix = "app")
@Data
public class AppConfig {
    
   
    private String inputFile;
    
   
    private String outputFile;
    
    /**
     * Search-related configuration
     */
    private SearchConfig search = new SearchConfig();
    
    /**
     * Browser automation configuration
     */
    private BrowserConfig browser = new BrowserConfig();
    
    /**
     * Data extraction configuration
     */
    private ExtractionConfig extraction = new ExtractionConfig();
    
    /**
     * Search configuration nested class
     */
    @Data
    public static class SearchConfig {
        private int maxResultsPerQuery = 5;
        private int delayBetweenSearches = 2000; // milliseconds
        private int maxRetries = 3;
        private String engine = "google";
    }
    
    /**
     * Browser configuration nested class
     */
    @Data
    public static class BrowserConfig {
        private boolean headless = true;
        private String type = "chrome";
        private int pageTimeout = 30; // seconds
        private int implicitWait = 10; // seconds
    }
    
    /**
     * Extraction configuration nested class
     */
    @Data
    public static class ExtractionConfig {
        private double minConfidence = 0.5;
        private int maxProfileUrls = 3;
    }
}
