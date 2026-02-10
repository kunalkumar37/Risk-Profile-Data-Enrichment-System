package com.riskprofile.orchestrator;

import com.riskprofile.config.AppConfig;
import com.riskprofile.model.*;
import com.riskprofile.service.CsvService;
import com.riskprofile.service.ExtractionService;
import com.riskprofile.service.QueryGenerationService;
import com.riskprofile.service.SearchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrator that coordinates the entire data enrichment pipeline.
 * 
 * This is the conductor of our orchestra. It doesn't do the actual work of
 * reading files, searching the web, or extracting data. Instead, it coordinates
 * all these activities in the correct sequence and handles the overall flow.
 * 
 * Think of this as the project manager of our system. It knows:
 * - What needs to happen in what order
 * - How to handle errors without crashing the entire process
 * - How to report progress and results
 * - When to move from one step to the next
 * 
 * PIPELINE FLOW:
 * 
 * 1. Read Input CSV → get list of UserRecords
 * 2. For each UserRecord:
 *    a. Generate search queries (1-3 queries per user)
 *    b. Execute each search query
 *    c. Collect all search results
 *    d. Extract information from results
 *    e. Create EnrichedUserRecord
 * 3. Write all EnrichedUserRecords to Output CSV
 * 
 * DESIGN DECISIONS:
 * 
 * - Sequential processing: We process one user at a time to keep things simple
 *   and respect rate limits. In a production system, we might add concurrency.
 * 
 * - Error isolation: If one user's enrichment fails, we continue with the rest.
 *   We don't want one bad record to crash the entire batch.
 * 
 * - Logging: We log progress at each step so you can see what's happening and
 *   debug issues. In production, these logs would go to a logging service.
 * 
 * - Separation of concerns: Each service handles one responsibility. The
 *   orchestrator just coordinates them. This makes testing and debugging easier.
 */
@Component
@Slf4j
public class EnrichmentOrchestrator {
    
    @Autowired
    private CsvService csvService;
    
    @Autowired
    private QueryGenerationService queryGenerationService;
    
    @Autowired
    private SearchService searchService;
    
    @Autowired
    private ExtractionService extractionService;
    
    @Autowired
    private AppConfig appConfig;
    
    /**
     * Executes the complete enrichment pipeline.
     * 
     * This is the main entry point for the entire process. When you run the
     * application, this method gets called and orchestrates everything.
     * 
     * The method follows a clear structure:
     * 1. Validate configuration
     * 2. Read input data
     * 3. Process each record
     * 4. Write output data
     * 5. Report results
     * 
     * We use try-catch blocks strategically. The outer try-catch handles
     * catastrophic failures (can't read input file, can't write output file).
     * Inner try-catch blocks handle individual record failures without stopping
     * the entire process.
     * 
     * @throws Exception if a critical error occurs that prevents completion
     */
    public void runEnrichmentPipeline() throws Exception {
        log.info("=".repeat(80));
        log.info("Starting Data Enrichment Pipeline");
        log.info("=".repeat(80));
        
        long startTime = System.currentTimeMillis();
        
        // Step 1: Read input CSV
        log.info("Step 1: Reading input CSV from: {}", appConfig.getInputFile());
        List<UserRecord> userRecords;
        try {
            userRecords = csvService.readInputCsv(appConfig.getInputFile());
            log.info("Successfully loaded {} user records", userRecords.size());
        } catch (Exception e) {
            log.error("FATAL: Failed to read input CSV: {}", e.getMessage(), e);
            throw new Exception("Cannot proceed without input data", e);
        }
        
        if (userRecords.isEmpty()) {
            log.warn("No user records found in input file. Nothing to process.");
            return;
        }
        
        // Step 2: Process each user record
        log.info("Step 2: Processing {} user records", userRecords.size());
        List<EnrichedUserRecord> enrichedRecords = new ArrayList<>();
        
        int successCount = 0;
        int failureCount = 0;
        
        for (int i = 0; i < userRecords.size(); i++) {
            UserRecord user = userRecords.get(i);
            
            log.info("-".repeat(80));
            log.info("Processing user {}/{}: {}", 
                    i + 1, userRecords.size(), user.getDescription());
            log.info("-".repeat(80));
            
            try {
                // Process this user and get enriched record
                EnrichedUserRecord enriched = processUser(user);
                enrichedRecords.add(enriched);
                successCount++;
                
                log.info("Successfully enriched user: {}", user.getId());
                
            } catch (Exception e) {
                log.error("Failed to enrich user {}: {}", user.getId(), e.getMessage(), e);
                
                // Create a partial enriched record even on failure
                // This ensures we don't lose the user in the output
                EnrichedUserRecord partial = EnrichedUserRecord.fromUserRecord(user);
                partial.setNotes("Enrichment failed: " + e.getMessage());
                enrichedRecords.add(partial);
                failureCount++;
            }
        }
        
        // Step 3: Write output CSV
        log.info("Step 3: Writing enriched data to: {}", appConfig.getOutputFile());
        try {
            csvService.writeOutputCsv(appConfig.getOutputFile(), enrichedRecords);
            log.info("Successfully wrote output CSV");
        } catch (Exception e) {
            log.error("FATAL: Failed to write output CSV: {}", e.getMessage(), e);
            throw new Exception("Output generation failed", e);
        }
        
        // Step 4: Report results
        long endTime = System.currentTimeMillis();
        long durationSeconds = (endTime - startTime) / 1000;
        
        log.info("=".repeat(80));
        log.info("Pipeline Execution Complete");
        log.info("=".repeat(80));
        log.info("Total records processed: {}", userRecords.size());
        log.info("Successful enrichments: {}", successCount);
        log.info("Failed enrichments: {}", failureCount);
        log.info("Total execution time: {} seconds", durationSeconds);
        log.info("Output file: {}", appConfig.getOutputFile());
        log.info("=".repeat(80));
    }
    
    /**
     * Processes a single user record through the complete enrichment flow.
     * 
     * This is where the actual work happens for each user. The flow is:
     * 1. Generate search queries tailored to this user
     * 2. Execute each search query
     * 3. Aggregate all search results
     * 4. Extract meaningful information from the results
     * 5. Return an enriched record
     * 
     * This method is called once per user record in the input CSV.
     * 
     * @param userRecord the user record to enrich
     * @return an EnrichedUserRecord with discovered information
     */
    private EnrichedUserRecord processUser(UserRecord userRecord) {
        
        // Step 2a: Generate search queries
        log.debug("Generating search queries...");
        List<SearchQuery> queries = queryGenerationService.generateQueries(userRecord);
        log.info("Generated {} search queries", queries.size());
        
        // Step 2b: Execute searches
        log.debug("Executing searches...");
        List<SearchResult> searchResults = new ArrayList<>();
        
        for (SearchQuery query : queries) {
            if (!queryGenerationService.isValidQuery(query.getQueryString())) {
                log.warn("Skipping invalid query: {}", query.getQueryString());
                continue;
            }
            
            log.info("Searching: {} (intent: {})", 
                    query.getQueryString(), query.getIntent());
            
            // Execute search with retry logic
            SearchResult result = searchService.executeSearchWithRetry(query);
            searchResults.add(result);
            
            if (result.isSuccessful()) {
                log.info("Found {} results for query: {}", 
                        result.getResultCount(), query.getQueryString());
            } else {
                log.warn("Search failed for query: {}", query.getQueryString());
            }
        }
        
        // Step 2c: Extract information
        log.debug("Extracting information from search results...");
        EnrichedUserRecord enriched = extractionService.extractInformation(
                userRecord, searchResults);
        
        return enriched;
    }
    
    /**
     * Validates that the configuration is correct before starting.
     * 
     * This is a defensive programming practice. We check that all required
     * configuration values are present and reasonable before we start processing.
     * This prevents cryptic errors later in the pipeline.
     * 
     * @throws IllegalStateException if configuration is invalid
     */
    public void validateConfiguration() {
        log.info("Validating configuration...");
        
        if (appConfig.getInputFile() == null || appConfig.getInputFile().isEmpty()) {
            throw new IllegalStateException("Input file path not configured");
        }
        
        if (appConfig.getOutputFile() == null || appConfig.getOutputFile().isEmpty()) {
            throw new IllegalStateException("Output file path not configured");
        }
        
        if (appConfig.getSearch().getMaxResultsPerQuery() < 1) {
            throw new IllegalStateException("Max results per query must be at least 1");
        }
        
        if (appConfig.getSearch().getDelayBetweenSearches() < 0) {
            throw new IllegalStateException("Delay between searches cannot be negative");
        }
        
        log.info("Configuration validated successfully");
    }
}
