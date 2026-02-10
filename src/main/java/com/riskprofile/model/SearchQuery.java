package com.riskprofile.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchQuery {
    
    /**
     * The actual search query string (e.g., "John Smith UPS Texas")
     */
    private String queryString;
    
    /**
     * The user record this query is associated with
     */
    private UserRecord userRecord;
    
    /**
     * The intent or purpose of this query
     * Examples: "general_profile", "company_verification", "location_check"
     */
    private String intent;
    
    /**
     * Priority level (higher numbers = higher priority)
     * This allows us to execute more important queries first
     */
    @Builder.Default
    private int priority = 1;
    
    /**
     * Creates a basic search query from a user record.
     * This is the simplest query: just combining name, company, and location.
     * 
     * @param userRecord the user record to create a query for
     * @return a SearchQuery configured for general profile searching
     */
    public static SearchQuery createBasicQuery(UserRecord userRecord) {
        StringBuilder queryBuilder = new StringBuilder();
        
        if (userRecord.getFullName() != null) {
            queryBuilder.append(userRecord.getFullName());
        }
        
        if (userRecord.getCompany() != null && !userRecord.getCompany().isEmpty()) {
            queryBuilder.append(" ").append(userRecord.getCompany());
        }
        
        if (userRecord.getLocation() != null && !userRecord.getLocation().isEmpty()) {
            queryBuilder.append(" ").append(userRecord.getLocation());
        }
        
        return SearchQuery.builder()
                .queryString(queryBuilder.toString().trim())
                .userRecord(userRecord)
                .intent("general_profile")
                .priority(1)
                .build();
    }
}
