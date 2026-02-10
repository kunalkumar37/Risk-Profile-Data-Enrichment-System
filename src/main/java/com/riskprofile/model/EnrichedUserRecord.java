package com.riskprofile.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnrichedUserRecord {
    
    // Original input fields
    private String id;
    private String fullName;
    private String inputCompany;
    private String inputLocation;
    
    // Enriched fields - these are what we discovered from the web
    
    /**
     * Whether we could confirm the company association from public sources
     */
    private boolean companyConfirmed;
    
    /**
     * Job title or role discovered from public sources
     */
    private String jobTitle;
    
    /**
     * URLs to public profiles (LinkedIn, company pages, etc.)
     * We use a List because a person might have multiple public profiles
     */
    @Builder.Default
    private List<String> profileUrls = new ArrayList<>();
    
    /**
     * Number of times this person was mentioned in the search results
     * This can be a signal of how prominent or public-facing they are
     */
    private int mentionsCount;
    
    /**
     * Any additional notes or observations from the extraction process
     * This is useful for debugging or understanding edge cases
     */
    private String notes;
    
    /**
     * Creates an EnrichedUserRecord from a base UserRecord.
     * This is a factory method that initializes the enriched record
     * with the original data, ready to be populated with discovered information.
     * 
     * @param userRecord the original input record
     * @return a new EnrichedUserRecord with base fields populated
     */
    public static EnrichedUserRecord fromUserRecord(UserRecord userRecord) {
        return EnrichedUserRecord.builder()
                .id(userRecord.getId())
                .fullName(userRecord.getFullName())
                .inputCompany(userRecord.getCompany())
                .inputLocation(userRecord.getLocation())
                .companyConfirmed(false)
                .mentionsCount(0)
                .profileUrls(new ArrayList<>())
                .build();
    }
    
    /**
     * Adds a profile URL if it's not already in the list.
     * This prevents duplicate URLs in our output.
     * 
     * @param url the profile URL to add
     */
    public void addProfileUrl(String url) {
        if (url != null && !url.trim().isEmpty() && !profileUrls.contains(url)) {
            profileUrls.add(url);
        }
    }
    
    /**
     * Formats the profile URLs as a semicolon-separated string for CSV output.
     * 
     * @return a string like "url1;url2;url3" or empty string if no URLs
     */
    public String getProfileUrlsAsString() {
        return String.join(";", profileUrls);
    }
}
