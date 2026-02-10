package com.riskprofile.service;

import com.riskprofile.config.AppConfig;
import com.riskprofile.model.EnrichedUserRecord;
import com.riskprofile.model.SearchResult;
import com.riskprofile.model.UserRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


@Service
@Slf4j
public class ExtractionService {
    
    @Autowired
    private AppConfig appConfig;
    
    // Common job title keywords we'll look for in search results
    // This is a simplified list - a production system would have hundreds of these
    private static final Set<String> JOB_TITLE_KEYWORDS = Set.of(
            "engineer", "developer", "manager", "director", "analyst", "consultant",
            "specialist", "coordinator", "lead", "senior", "junior", "architect",
            "designer", "scientist", "researcher", "officer", "executive", "president",
            "ceo", "cto", "cfo", "coo", "vice president", "vp", "supervisor",
            "technician", "administrator", "associate", "assistant", "representative"
    );
    
    // Patterns for extracting job titles from text
    // These regular expressions look for common patterns like "Senior Engineer at UPS"
    private static final List<Pattern> JOB_TITLE_PATTERNS = Arrays.asList(
            Pattern.compile("(?i)(\\w+\\s+)?(?:" + String.join("|", JOB_TITLE_KEYWORDS) + ")(?:\\s+\\w+)?"),
            Pattern.compile("(?i)(?:works? as|position as|role as)\\s+([^,\\.]+)"),
            Pattern.compile("(?i)([A-Z][a-z]+(?:\\s+[A-Z][a-z]+)*)\\s+at\\s+")
    );
    
    /**
     * Enriches a user record by extracting information from multiple search results.
     * 
     * This is the main method of the extraction service. It takes the original
     * user record and all the search results we gathered for that person, and
     * produces an enriched record with discovered information.
     * 
     * The method aggregates information across all search results to build
     * confidence. If we see the same job title in multiple results, we're more
     * confident it's correct. If we see the company name mentioned frequently,
     * we can confirm the association.
     * 
     * @param userRecord the original input record
     * @param searchResults all search results for this user (from different queries)
     * @return an EnrichedUserRecord with extracted information
     */
    public EnrichedUserRecord extractInformation(UserRecord userRecord, 
                                                  List<SearchResult> searchResults) {
        
        log.info("Extracting information for user: {}", userRecord.getDescription());
        
        // Start with a fresh enriched record based on the input
        EnrichedUserRecord enriched = EnrichedUserRecord.fromUserRecord(userRecord);
        
        // Count how many results we're processing
        int totalResults = searchResults.stream()
                .mapToInt(sr -> sr.getItems().size())
                .sum();
        
        log.debug("Processing {} total search result items", totalResults);
        
        // Track potential job titles we find with their frequency
        // We use a map to count how many times we see each title
        Map<String, Integer> jobTitleCandidates = new HashMap<>();
        
        // Track URLs that look like profiles
        Set<String> profileUrlCandidates = new TreeSet<>();
        
        // Track company mentions
        int companyMentions = 0;
        int totalMentions = 0;
        
        // Process each search result
        for (SearchResult searchResult : searchResults) {
            if (!searchResult.isSuccessful()) {
                continue;  // Skip failed searches
            }
            
            // Process each result item (individual web page in the results)
            for (SearchResult.ResultItem item : searchResult.getItems()) {
                totalMentions++;
                
                // Extract profile URLs
                if (item.looksLikeProfile()) {
                    profileUrlCandidates.add(item.getUrl());
                    log.debug("Found potential profile URL: {}", item.getUrl());
                }
                
                // Check for company mentions
                if (userRecord.getCompany() != null && item.mentionsCompany(userRecord.getCompany())) {
                    companyMentions++;
                }
                
                // Extract potential job titles from title and snippet
                String combinedText = item.getTitle() + " " + item.getSnippet();
                List<String> titlesFound = extractJobTitles(combinedText);
                
                for (String title : titlesFound) {
                    jobTitleCandidates.merge(title, 1, Integer::sum);
                }
            }
        }
        
        // Now make decisions based on what we found
        
        // Set company confirmation
        // We confirm if the company is mentioned in more than 30% of results
        if (totalMentions > 0) {
            double confirmationThreshold = 0.3;
            boolean confirmed = (double) companyMentions / totalMentions > confirmationThreshold;
            enriched.setCompanyConfirmed(confirmed);
            
            log.debug("Company mentions: {}/{} = {}% (threshold: {}%)", 
                    companyMentions, totalMentions, 
                    (companyMentions * 100.0 / totalMentions),
                    (confirmationThreshold * 100));
        }
        
        // Select the most frequently mentioned job title
        if (!jobTitleCandidates.isEmpty()) {
            String mostLikelyTitle = jobTitleCandidates.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);
            
            enriched.setJobTitle(mostLikelyTitle);
            log.debug("Selected job title: {} (appeared {} times)", 
                    mostLikelyTitle, jobTitleCandidates.get(mostLikelyTitle));
        }
        
        // Add profile URLs (up to the configured maximum)
        int maxUrls = appConfig.getExtraction().getMaxProfileUrls();
        profileUrlCandidates.stream()
                .limit(maxUrls)
                .forEach(enriched::addProfileUrl);
        
        // Set mention count
        enriched.setMentionsCount(totalMentions);
        
        // Add notes about data quality
        StringBuilder notes = new StringBuilder();
        if (totalMentions == 0) {
            notes.append("No search results found. ");
        }
        if (!enriched.isCompanyConfirmed() && userRecord.getCompany() != null) {
            notes.append("Could not confirm company association. ");
        }
        if (enriched.getJobTitle() == null) {
            notes.append("No job title found. ");
        }
        
        enriched.setNotes(notes.toString().trim());
        
        log.info("Extraction complete for {}: company_confirmed={}, job_title={}, urls={}, mentions={}", 
                userRecord.getId(),
                enriched.isCompanyConfirmed(),
                enriched.getJobTitle(),
                enriched.getProfileUrls().size(),
                enriched.getMentionsCount());
        
        return enriched;
    }
    
    /**
     * Extracts potential job titles from a piece of text.
     * 
     * This method applies several regular expression patterns to find text
     * that looks like a job title. It's not perfect - it will miss some titles
     * and might extract false positives - but it works reasonably well for
     * common cases.
     * 
     * The strategy is to look for:
     * 1. Known job title keywords (engineer, manager, etc.)
     * 2. Patterns like "works as [title]" or "[title] at [company]"
     * 3. Capitalized phrases that appear near keywords
     * 
     * @param text the text to extract job titles from
     * @return a list of potential job titles found in the text
     */
    private List<String> extractJobTitles(String text) {
        List<String> titles = new ArrayList<>();
        
        if (text == null || text.isEmpty()) {
            return titles;
        }
        
        // Apply each pattern to the text
        for (Pattern pattern : JOB_TITLE_PATTERNS) {
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                // Extract the matched text
                String candidate = matcher.group(1) != null ? matcher.group(1) : matcher.group(0);
                
                // Clean up the candidate
                candidate = candidate.trim();
                
                // Validate it's a reasonable job title
                if (isValidJobTitle(candidate)) {
                    titles.add(candidate);
                    log.trace("Found job title candidate: '{}'", candidate);
                }
            }
        }
        
        return titles;
    }
    
    /**
     * Validates whether a string looks like a reasonable job title.
     * 
     * This applies some basic sanity checks:
     * - Not too short (at least 5 characters)
     * - Not too long (less than 50 characters)
     * - Contains at least one job title keyword
     * - Doesn't contain certain suspicious patterns
     * 
     * @param candidate the potential job title to validate
     * @return true if this looks like a valid job title
     */
    private boolean isValidJobTitle(String candidate) {
        if (candidate == null || candidate.length() < 5 || candidate.length() > 50) {
            return false;
        }
        
        // Must contain at least one known job title keyword
        String lowerCandidate = candidate.toLowerCase();
        boolean containsKeyword = JOB_TITLE_KEYWORDS.stream()
                .anyMatch(lowerCandidate::contains);
        
        if (!containsKeyword) {
            return false;
        }
        
        // Should not contain certain patterns that indicate it's not a title
        if (lowerCandidate.contains("http") || 
            lowerCandidate.contains("www") ||
            lowerCandidate.contains("@")) {
            return false;
        }
        
        return true;
    }
}
