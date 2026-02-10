package com.riskprofile.service;

import com.riskprofile.config.AppConfig;
import com.riskprofile.model.SearchQuery;
import com.riskprofile.model.SearchResult;
import io.github.bonigarcia.wdm.WebDriverManager;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;


@Service
@Slf4j
public class SearchService {
    
    @Autowired
    private AppConfig appConfig;
    
    private WebDriver driver;
    private WebDriverWait wait;
    
    /**
     * Initializes the web driver after the bean is constructed.
     * 
     * This method is called automatically by Spring after the service is created.
     * We set up the browser configuration here based on our application settings.
     * 
     * The @PostConstruct annotation ensures this runs before the service is used.
     */
    @PostConstruct
    public void initializeDriver() {
        log.info("Initializing WebDriver for browser automation...");
        
        try {
            // WebDriverManager automatically downloads and configures the correct
            // browser driver for your system. This is much better than manually
            // managing driver executables.
            WebDriverManager.chromedriver().setup();
            
            // Configure Chrome options
            ChromeOptions options = new ChromeOptions();
            
            // Headless mode means the browser runs without a visible window
            // This is faster and works better in server environments
            if (appConfig.getBrowser().isHeadless()) {
                options.addArguments("--headless=new");
                log.info("Running browser in headless mode");
            }
            
            // Additional options for stability and performance
            options.addArguments("--no-sandbox");  // Needed for some environments
            options.addArguments("--disable-dev-shm-usage");  // Overcome limited resource problems
            options.addArguments("--disable-gpu");  // Applicable to Windows
            options.addArguments("--window-size=1920,1080");  // Set window size
            
            // Optional: Set a user agent to identify our bot honestly
            // options.addArguments("user-agent=RiskProfileBot/1.0");
            
            driver = new ChromeDriver(options);
            
            // Set timeouts based on configuration
            driver.manage().timeouts()
                    .pageLoadTimeout(Duration.ofSeconds(appConfig.getBrowser().getPageTimeout()));
            driver.manage().timeouts()
                    .implicitlyWait(Duration.ofSeconds(appConfig.getBrowser().getImplicitWait()));
            
            // WebDriverWait allows us to wait for specific conditions
            wait = new WebDriverWait(driver, Duration.ofSeconds(10));
            
            log.info("WebDriver initialized successfully");
            
        } catch (Exception e) {
            log.error("Failed to initialize WebDriver: {}", e.getMessage(), e);
            throw new RuntimeException("Could not initialize browser automation", e);
        }
    }
    
    /**
     * Cleans up the web driver when the application shuts down.
     * 
     * It's important to close the browser properly to avoid leaving orphaned
     * browser processes running. The @PreDestroy annotation ensures this runs
     * when the Spring container is shutting down.
     */
    @PreDestroy
    public void cleanupDriver() {
        if (driver != null) {
            log.info("Shutting down WebDriver...");
            try {
                driver.quit();
                log.info("WebDriver shut down successfully");
            } catch (Exception e) {
                log.warn("Error while closing WebDriver: {}", e.getMessage());
            }
        }
    }
    
    /**
     * Executes a search query and returns structured results.
     * 
     * This method navigates to Google, enters the search query, waits for results
     * to load, and then extracts the relevant information from the results page.
     * 
     * The process mirrors what a human would do:
     * 1. Go to google.com
     * 2. Find the search box
     * 3. Type the query
     * 4. Press Enter
     * 5. Wait for results to appear
     * 6. Read the results
     * 
     * @param query the search query to execute
     * @return a SearchResult containing the found web pages
     */
    public SearchResult executeSearch(SearchQuery query) {
        log.info("Executing search for query: {}", query.getQueryString());
        
        SearchResult.SearchResultBuilder resultBuilder = SearchResult.builder()
                .query(query)
                .timestamp(System.currentTimeMillis());
        
        try {
            // Navigate to Google
            driver.get("https://www.google.com");
            
            // Implement rate limiting - sleep between requests
            // This is important to be a good citizen and avoid overwhelming the server
            Thread.sleep(appConfig.getSearch().getDelayBetweenSearches());
            
            // Find the search input box
            // Google's search box has the name attribute "q"
            WebElement searchBox = driver.findElement(By.name("q"));
            
            // Type the query and submit
            searchBox.sendKeys(query.getQueryString());
            searchBox.submit();
            
            // Wait a moment for results to load
            // In a production system, we'd use explicit waits for specific elements
            Thread.sleep(2000);
            
            // Extract search results
            List<SearchResult.ResultItem> items = extractSearchResults();
            
            // Limit results based on configuration
            int maxResults = appConfig.getSearch().getMaxResultsPerQuery();
            if (items.size() > maxResults) {
                items = items.subList(0, maxResults);
            }
            
            resultBuilder.items(items);
            resultBuilder.successful(true);
            
            log.info("Search successful. Found {} results for: {}", 
                    items.size(), query.getQueryString());
            
        } catch (Exception e) {
            log.error("Search failed for query '{}': {}", 
                    query.getQueryString(), e.getMessage(), e);
            resultBuilder.successful(false);
            resultBuilder.errorMessage(e.getMessage());
        }
        
        return resultBuilder.build();
    }
    
    /**
     * Extracts search result items from the current Google results page.
     * 
     * This method looks for the standard Google search result elements and
     * extracts the URL, title, and snippet from each result.
     * 
     * Google's search results have a specific structure:
     * - Each result is in a div with specific class names
     * - The title is in an h3 tag
     * - The URL is in a cite tag or as an href
     * - The snippet is in a div with specific classes
     * 
     * This structure can change, so this code might need updates if Google
     * redesigns their results page. That's a tradeoff of web scraping.
     * 
     * @return a list of ResultItem objects extracted from the page
     */
    private List<SearchResult.ResultItem> extractSearchResults() {
        List<SearchResult.ResultItem> items = new java.util.ArrayList<>();
        
        try {
            // Google search results are typically in divs with class containing "g"
            // This is a simplified selector - you may need to adjust based on Google's current structure
            List<WebElement> searchResults = driver.findElements(By.cssSelector("div.g"));
            
            log.debug("Found {} potential search result elements", searchResults.size());
            
            for (WebElement result : searchResults) {
                try {
                    // Extract title (usually in an h3 tag)
                    String title = "";
                    try {
                        WebElement titleElement = result.findElement(By.tagName("h3"));
                        title = titleElement.getText();
                    } catch (NoSuchElementException e) {
                        // Some results might not have a title
                        continue;
                    }
                    
                    // Extract URL (from the parent anchor tag of the h3)
                    String url = "";
                    try {
                        WebElement linkElement = result.findElement(By.tagName("a"));
                        url = linkElement.getAttribute("href");
                    } catch (NoSuchElementException e) {
                        continue;
                    }
                    
                    // Extract snippet (description text)
                    String snippet = "";
                    try {
                        // Snippets are often in divs with specific data attributes or classes
                        // This is a simplified approach
                        List<WebElement> divs = result.findElements(By.tagName("div"));
                        for (WebElement div : divs) {
                            String text = div.getText();
                            if (text != null && !text.isEmpty() && !text.equals(title)) {
                                snippet = text;
                                break;
                            }
                        }
                    } catch (Exception e) {
                        // Snippet is optional
                    }
                    
                    // Only add if we have at least a title and URL
                    if (!title.isEmpty() && !url.isEmpty() && url.startsWith("http")) {
                        SearchResult.ResultItem item = SearchResult.ResultItem.builder()
                                .title(title)
                                .url(url)
                                .snippet(snippet)
                                .build();
                        
                        items.add(item);
                        log.debug("Extracted result: {} - {}", title, url);
                    }
                    
                } catch (Exception e) {
                    log.debug("Error extracting individual result: {}", e.getMessage());
                    // Continue with next result
                }
            }
            
        } catch (Exception e) {
            log.error("Error extracting search results: {}", e.getMessage(), e);
        }
        
        return items;
    }
    
    /**
     * Executes a search with retry logic for better reliability.
     * 
     * Network issues, timeouts, and temporary failures are common when working
     * with web automation. This method implements a simple retry mechanism to
     * handle transient failures.
     * 
     * @param query the search query to execute
     * @return a SearchResult, possibly after multiple attempts
     */
    public SearchResult executeSearchWithRetry(SearchQuery query) {
        int maxRetries = appConfig.getSearch().getMaxRetries();
        SearchResult result = null;
        
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            result = executeSearch(query);
            
            if (result.isSuccessful()) {
                return result;
            }
            
            if (attempt < maxRetries) {
                log.warn("Search attempt {} failed, retrying... ({}/{})", 
                        attempt, attempt, maxRetries);
                try {
                    // Exponential backoff - wait longer between each retry
                    Thread.sleep(attempt * 1000L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        log.error("Search failed after {} attempts for query: {}", 
                maxRetries, query.getQueryString());
        return result;
    }
}
