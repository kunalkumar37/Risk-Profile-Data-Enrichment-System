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
public class SearchResult {
    
    /**
     * The original query that produced these results
     */
    private SearchQuery query;
    
    /**
     * List of individual result items (web pages found)
     */
    @Builder.Default
    private List<ResultItem> items = new ArrayList<>();
    
    /**
     * Whether the search was successful
     */
    private boolean successful;
    
    /**
     * Any error message if the search failed
     */
    private String errorMessage;
    
    /**
     * Timestamp when this search was performed
     */
    private long timestamp;
    
    /**
     * Represents a single item in the search results.
     * This is one web page that matched our search query.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResultItem {
        /**
         * The URL of the web page
         */
        private String url;
        
        /**
         * The title of the web page (what you see as the blue link)
         */
        private String title;
        
        /**
         * A snippet or preview of the page content
         */
        private String snippet;
        
        /**
         * Checks if this result item appears to be a profile page.
         * This is a simple heuristic based on common patterns in URLs.
         * 
         * @return true if the URL suggests this is a profile page
         */
        public boolean looksLikeProfile() {
            if (url == null) return false;
            String lowerUrl = url.toLowerCase();
            return lowerUrl.contains("linkedin.com/in/") ||
                   lowerUrl.contains("twitter.com/") ||
                   lowerUrl.contains("github.com/") ||
                   lowerUrl.contains("profile") ||
                   lowerUrl.contains("about") ||
                   lowerUrl.contains("people");
        }
        
        /**
         * Checks if this result mentions a specific company.
         * 
         * @param company the company name to check for
         * @return true if the title or snippet mentions the company
         */
        public boolean mentionsCompany(String company) {
            if (company == null || company.isEmpty()) return false;
            String lowerCompany = company.toLowerCase();
            String searchText = (title + " " + snippet).toLowerCase();
            return searchText.contains(lowerCompany);
        }
    }
    
    /**
     * Adds a result item to this search result.
     * 
     * @param item the result item to add
     */
    public void addItem(ResultItem item) {
        if (items == null) {
            items = new ArrayList<>();
        }
        items.add(item);
    }
    
    /**
     * Gets the count of result items.
     * 
     * @return the number of results found
     */
    public int getResultCount() {
        return items != null ? items.size() : 0;
    }
}
