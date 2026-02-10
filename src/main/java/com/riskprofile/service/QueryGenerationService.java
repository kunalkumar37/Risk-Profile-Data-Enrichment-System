package com.riskprofile.service;

import com.riskprofile.model.SearchQuery;
import com.riskprofile.model.UserRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;


@Service
@Slf4j
public class QueryGenerationService {
    
    /**
     * Generates a list of search queries for a given user record.
     * 
     * The method creates multiple queries with different strategies to maximize
     * the chance of finding useful information. Each query has a specific intent
     * and priority.
     * 
     * @param userRecord the user record to generate queries for
     * @return a list of SearchQuery objects, ordered by priority
     */
    public List<SearchQuery> generateQueries(UserRecord userRecord) {
        List<SearchQuery> queries = new ArrayList<>();
        
        log.debug("Generating search queries for: {}", userRecord.getDescription());
        
        // Query 1: Primary broad query combining all available fields
        // This is our main query and gets the highest priority
        queries.add(createPrimaryQuery(userRecord));
        
        // Query 2: Professional profile focused query
        // This specifically targets LinkedIn and other professional sites
        if (userRecord.getCompany() != null && !userRecord.getCompany().isEmpty()) {
            queries.add(createProfileQuery(userRecord));
        }
        
        // Query 3: Company verification query
        // This helps us confirm the person works at the stated company
        if (userRecord.getCompany() != null && !userRecord.getCompany().isEmpty()) {
            queries.add(createCompanyVerificationQuery(userRecord));
        }
        
        log.info("Generated {} search queries for user: {}", queries.size(), userRecord.getId());
        
        return queries;
    }
    
    /**
     * Creates the primary search query combining name, company, and location.
     * 
     * This query is designed to be broad enough to catch various types of
     * mentions while still being specific enough to return relevant results.
     * 
     * @param userRecord the user record
     * @return a SearchQuery for general profile searching
     */
    private SearchQuery createPrimaryQuery(UserRecord userRecord) {
        StringBuilder queryBuilder = new StringBuilder();
        
        // Always include the name as the anchor of the query
        queryBuilder.append(userRecord.getFullName());
        
        // Add company if available - this significantly narrows results
        if (userRecord.getCompany() != null && !userRecord.getCompany().isEmpty()) {
            queryBuilder.append(" ").append(userRecord.getCompany());
        }
        
        // Add location if available - helps disambiguate common names
        if (userRecord.getLocation() != null && !userRecord.getLocation().isEmpty()) {
            queryBuilder.append(" ").append(userRecord.getLocation());
        }
        
        return SearchQuery.builder()
                .queryString(queryBuilder.toString().trim())
                .userRecord(userRecord)
                .intent("general_profile")
                .priority(3)  // Highest priority
                .build();
    }
    
    /**
     * Creates a query focused on finding professional profiles.
     * 
     * By adding "LinkedIn" or "profile" to the query, we bias the results
     * toward professional networking sites where we're more likely to find
     * job titles and employment history.
     * 
     * @param userRecord the user record
     * @return a SearchQuery for finding professional profiles
     */
    private SearchQuery createProfileQuery(UserRecord userRecord) {
        // We create two variations and pick the best one based on available data
        String baseQuery = userRecord.getFullName() + " " + userRecord.getCompany();
        
        // If we have location, use "profile" keyword, otherwise use "LinkedIn"
        // LinkedIn is more specific but might miss other useful profile sites
        String keyword = (userRecord.getLocation() != null && !userRecord.getLocation().isEmpty()) 
                ? "profile" 
                : "LinkedIn";
        
        String queryString = baseQuery + " " + keyword;
        
        return SearchQuery.builder()
                .queryString(queryString)
                .userRecord(userRecord)
                .intent("professional_profile")
                .priority(2)  // Medium priority
                .build();
    }
    
    /**
     * Creates a query to verify company association.
     * 
     * This query omits location to potentially find company directories,
     * press releases, or other official sources that confirm employment.
     * 
     * @param userRecord the user record
     * @return a SearchQuery for verifying company association
     */
    private SearchQuery createCompanyVerificationQuery(UserRecord userRecord) {
        String queryString = userRecord.getFullName() + " " + userRecord.getCompany();
        
        return SearchQuery.builder()
                .queryString(queryString)
                .userRecord(userRecord)
                .intent("company_verification")
                .priority(1)  // Lower priority
                .build();
    }
    
    /**
     * Validates that a query string is reasonable before executing it.
     * 
     * This prevents us from executing queries that are too short (likely to
     * return irrelevant results) or too long (might not match anything).
     * 
     * @param queryString the query to validate
     * @return true if the query is valid, false otherwise
     */
    public boolean isValidQuery(String queryString) {
        if (queryString == null || queryString.trim().isEmpty()) {
            return false;
        }
        
        // Query should have at least 2 words (typically name is 2+ words)
        String[] words = queryString.trim().split("\\s+");
        if (words.length < 2) {
            log.warn("Query too short: {}", queryString);
            return false;
        }
        
        // Query shouldn't be excessively long (arbitrary limit of 100 chars)
        if (queryString.length() > 100) {
            log.warn("Query too long: {}", queryString);
            return false;
        }
        
        return true;
    }
}
