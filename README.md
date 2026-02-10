# Risk Profile Data Enrichment System

A Spring Boot-based data enrichment pipeline that uses browser automation to discover and extract publicly available information about individuals from web sources.

## Table of Contents

1. [Overview](#overview)
2. [Architecture & Design](#architecture--design)
3. [Technology Stack](#technology-stack)
4. [How It Works](#how-it-works)
5. [Setup & Installation](#setup--installation)
6. [Running the Application](#running-the-application)
7. [Configuration](#configuration)
8. [Query Strategy](#query-strategy)
9. [Extraction Logic](#extraction-logic)
10. [Ethical Considerations](#ethical-considerations)
11. [Limitations & Tradeoffs](#limitations--tradeoffs)
12. [Future Improvements](#future-improvements)
13. [Troubleshooting](#troubleshooting)

---

## Overview

This application implements an automated data enrichment pipeline that takes basic user information (name, company, location) and enriches it with publicly available information discovered through web searches. The system uses Selenium WebDriver for browser automation to perform searches and extract structured data from unstructured web content.

### What Does It Do?

Given an input CSV file with basic user information, the system performs the following operations for each user. It generates intelligent search queries based on the available information, executes these queries using automated web searches, extracts meaningful signals from the search results including job titles, company verification, professional profile URLs, and mention counts, and finally writes the enriched data to an output CSV file.

The entire process is automated, requiring no manual intervention once configured and started.

---

## Architecture & Design

The system follows a layered architecture with clear separation of concerns. This design makes the code maintainable, testable, and extensible.

### Component Overview

The architecture consists of several key components, each with a specific responsibility. The Orchestrator layer contains the EnrichmentOrchestrator which coordinates the entire pipeline flow and handles error recovery and progress tracking. The Service layer includes the CsvService for reading and writing CSV files, the QueryGenerationService for creating search queries from user data, the SearchService for executing web searches using browser automation, and the ExtractionService for analyzing search results and extracting information. The Model layer contains data classes including UserRecord for input data, EnrichedUserRecord for output data, SearchQuery for query metadata, and SearchResult for search result data. Finally, the Configuration layer holds the AppConfig which manages application settings from YAML files.

### Design Principles

The system is built on several key design principles. Each component has a single, well-defined responsibility following the Single Responsibility Principle. Services depend on abstractions rather than concrete implementations, making the code more flexible and testable. The system is designed to be fail-safe, where errors in processing one record don't crash the entire batch. All configurable parameters are externalized to YAML files, allowing behavior changes without code modification. The code includes extensive logging to understand what's happening at each step, making debugging and monitoring straightforward.

### Data Flow

The data flows through the system in a clear, linear fashion. It begins when the CsvService reads the input CSV file and converts each row into a UserRecord object. Then the Orchestrator takes each UserRecord and passes it to the QueryGenerationService, which creates one or more SearchQuery objects tailored to that user. These SearchQuery objects are sent to the SearchService, which uses Selenium WebDriver to execute searches and returns SearchResult objects containing the found web pages. The ExtractionService analyzes all SearchResult objects for a user and creates an EnrichedUserRecord containing the discovered information. Finally, the Orchestrator collects all EnrichedUserRecord objects and the CsvService writes them to the output CSV file.

---

## Technology Stack

### Core Framework

We're using Spring Boot 3.2.0 as our application framework. Spring Boot provides dependency injection, configuration management, and application lifecycle management, which significantly reduces boilerplate code and helps us focus on business logic rather than infrastructure concerns.

### Dependencies

The Apache Commons CSV library (version 1.10.0) handles all CSV parsing and writing, taking care of edge cases like quoted fields and special characters. Selenium WebDriver (version 4.15.0) drives browser automation, allowing us to interact with web pages as a user would. WebDriverManager (version 5.6.2) automatically downloads and configures browser drivers, eliminating manual driver management. JSoup (version 1.17.1) provides HTML parsing capabilities, making it easier to extract data from web pages when needed. Project Lombok reduces boilerplate code in our Java classes by auto-generating getters, setters, and other common methods. Finally, SLF4J and Logback handle logging throughout the application.

### Why These Choices?

We chose Java and Spring Boot for this assignment despite the preference for Node.js or Python because Spring's dependency injection and configuration management make the code more maintainable and professional. The strong typing in Java helps catch errors at compile time rather than runtime. Spring Boot's ecosystem provides production-ready features like health checks, metrics, and external configuration, and the modular architecture translates well to microservices if needed in the future.

Selenium was chosen for browser automation because it provides reliable cross-browser support and handles JavaScript-heavy pages correctly. It has excellent Java support with mature libraries, can be run in headless mode for server environments, and has good community support and documentation.

---

## How It Works

### Step-by-Step Process

The application starts when you run the main class, which triggers Spring Boot initialization. Spring Boot scans for components, initializes beans, and injects dependencies. The DataEnrichmentApplication's run method is called, which creates the EnrichmentOrchestrator and validates the configuration.

The orchestrator then reads the input CSV file using the CsvService, converting each row into a UserRecord object. For each user in the input, the orchestrator initiates the enrichment process.

The enrichment process for each user follows a specific flow. The QueryGenerationService generates multiple search queries based on the user's name, company, and location. For each query, the SearchService opens a browser using Selenium, navigates to Google, enters the search query and submits it, waits for results to load, and extracts the titles, URLs, and snippets from the search results page. All search results are collected and passed to the ExtractionService.

The ExtractionService analyzes all search results looking for patterns that indicate job titles, counts how many results mention the user's company, identifies URLs that look like professional profiles, and creates an EnrichedUserRecord with all discovered information. Once all users are processed, the CsvService writes all enriched records to the output CSV file.

### Query Generation Strategy

For each user, we generate multiple search queries with different strategies to maximize information discovery. The primary query combines name plus company plus location, giving us something like "John Smith UPS Texas". This broad query catches various types of mentions. The profile-focused query adds keywords like "LinkedIn" or "profile" to target professional networking sites, for example "John Smith UPS LinkedIn". The company verification query uses just name and company without location to find company directories or press releases, such as "John Smith UPS".

Each query has a priority level, and we process higher-priority queries first. This approach balances thoroughness with efficiency, as we're not just running one query and hoping for the best, but we're also not running dozens of queries that would slow everything down.

---

## Setup & Installation

### Prerequisites

You will need Java Development Kit (JDK) 17 or higher installed and configured in your PATH. You can verify this by running `java -version` in your terminal. You also need Apache Maven 3.6 or higher for building the project, which you can verify with `mvn -version`. For the browser automation to work, you need Google Chrome installed on your system, though the exact version doesn't matter because WebDriverManager handles the driver automatically. Finally, you need an internet connection for web searches and for Maven to download dependencies.

### Installation Steps

First, clone or download this project to your local machine. Navigate to the project root directory in your terminal. Run `mvn clean install` to download all dependencies and compile the project. This step might take a few minutes the first time as Maven downloads all required libraries.

Verify that the input.csv file exists in the project root directory. If you want to use your own data, edit this file following the format shown in the provided sample. Review the application.yml file in src/main/resources to understand the configuration options. You can modify settings like headless mode, search delays, and file paths to suit your needs.

---

## Running the Application

### Using Maven

The simplest way to run the application is using Maven. From the project root directory, execute `mvn spring-boot:run`. This command compiles the code if needed and starts the application.

You'll see log output showing the progress as each user is processed. The application will automatically exit when all users have been processed or if a fatal error occurs. When complete, check the output.csv file in the project root for the enriched data.

### Using JAR File

For a more production-like execution, you can build and run a standalone JAR file. First, build the JAR by running `mvn clean package`. This creates a JAR file in the target directory. Then run the JAR with `java -jar target/data-enrichment-1.0.0.jar`.

This approach is useful for deploying to servers or running in containers.

### Debugging Mode

If you want to see the browser in action during searches, you can run in debugging mode. Open src/main/resources/application.yml and change `headless: true` to `headless: false` under the browser section. Now when you run the application with `mvn spring-boot:run`, you'll see Chrome windows opening and the searches happening in real time. This is very helpful for understanding what the system is doing and for troubleshooting issues.

---

## Configuration

All application settings are in `src/main/resources/application.yml`. Understanding this file helps you customize the system's behavior without touching the code.

### File Paths

The `input-file` setting specifies where to read input data from, defaulting to "input.csv" in the project root. The `output-file` setting specifies where to write enriched data, defaulting to "output.csv" in the project root. You can use absolute paths or relative paths from the project root.

### Search Configuration

The `max-results-per-query` setting determines how many search results to process per query. Higher values give more data but take longer. The `delay-between-searches` setting is crucial for being a good web citizen. This is the pause in milliseconds between search requests. The default of 2000 milliseconds (2 seconds) is reasonable for avoiding rate limits. The `max-retries` setting specifies how many times to retry a failed search, helping handle temporary network issues. The `engine` setting currently supports "google" with potential for other search engines in the future.

### Browser Settings

The `headless` setting, when true, runs Chrome without a visible window, which is faster and works better in server environments. When false, you'll see the browser windows during execution, which is useful for debugging. The `type` setting currently supports "chrome" with potential support for Firefox and Edge in the future. The `page-timeout` sets the maximum seconds to wait for a page to load before timing out. The `implicit-wait` is the default seconds to wait when looking for elements on a page.

### Extraction Settings

The `min-confidence` setting is currently not fully implemented but is intended for future use in filtering low-confidence extractions. The `max-profile-urls` setting limits how many profile URLs to include per person in the output, preventing the output from becoming unwieldy if someone has many online profiles.

---

## Query Strategy

The query generation strategy is crucial to the success of this system. Good queries lead to good results, while poor queries waste time and return irrelevant information.

### Multiple Queries Per User

We generate multiple queries for each user rather than just one because different queries surface different types of information. A query with location might find local news mentions, while a query without location might find company directories. A query with "LinkedIn" specifically targets professional networking sites. By using multiple strategies, we cast a wider net while still maintaining focus.

### Query Composition

Each query is carefully constructed from the available data. We always start with the person's full name as the anchor of the query, since that's our primary identifier. We add the company name if available because this significantly narrows the results and helps disambiguate common names. We include the location when it makes sense because it helps distinguish between people with the same name in different places.

We avoid making queries too long because search engines might not match all terms, effectively ignoring some of them. We also avoid queries that are too short because they return too many irrelevant results. The sweet spot is typically three to five words.

### Priority System

Queries are assigned priorities so we can execute the most important ones first. The highest priority goes to comprehensive queries that combine all available information. Medium priority is assigned to specialized queries targeting specific types of information like professional profiles. Lower priority goes to verification queries that help confirm information we've already found.

If we implemented time budgets (a future improvement), we could skip low-priority queries when time is limited, ensuring we always get the most important information first.

---

## Extraction Logic

Extracting structured data from unstructured search results is challenging because we're working with natural language text that wasn't designed to be machine-readable.

### Job Title Extraction

We use pattern matching to find potential job titles in the text. The system maintains a list of common job title keywords like "engineer", "manager", "director", and so on. We search for these keywords in the search result titles and snippets using regular expressions.

We look for patterns like "works as [title]", "[title] at [company]", or just the presence of job title keywords in capitalized phrases. When we find multiple potential titles, we use frequency as a confidence signal. If the same title appears in multiple search results, we're more confident it's correct.

The system validates extracted titles to ensure they're reasonable. We check that they're not too short (likely just a keyword match) or too long (likely a whole sentence). We verify they contain at least one known job title keyword. We reject titles that contain suspicious patterns like URLs or email addresses.

### Company Verification

To confirm company association, we count how many search results mention the company name in connection with the person. We calculate a confirmation ratio by dividing the number of results mentioning the company by the total number of results.

If more than thirty percent of results mention the company, we consider it confirmed. This threshold is configurable and was chosen based on experimentation. It's high enough to avoid false positives from incidental mentions but low enough to confirm even when some results are irrelevant.

### Profile URL Detection

We identify profile URLs using heuristics based on common URL patterns. LinkedIn profile URLs contain "/in/" in the path. Twitter profiles contain "twitter.com/" followed by a username. GitHub profiles follow a similar pattern. Company "About" pages often contain words like "about", "people", or "profile" in the URL.

We limit the number of profile URLs we extract per person to avoid cluttering the output with dozens of links. We prioritize URLs from well-known professional networking sites.

### Mention Counting

We simply count how many search result items we found for each person across all queries. This gives us a rough signal of how prominent or public-facing the person is. Someone with dozens of mentions might be a public speaker, executive, or researcher, while someone with only a few mentions might be more private or junior in their career.

### Quality Signals

Throughout the extraction process, we generate quality signals that help assess the reliability of the extracted data. These include the number of search results processed, the number of queries that succeeded versus failed, the diversity of sources (different domains), and the consistency of information across multiple results.

---

## Ethical Considerations

Building systems that automatically gather information about people requires careful ethical consideration. We've designed this system with several important principles in mind.

### Public Information Only

The system only accesses information that is publicly available without authentication. We don't bypass paywalls, we don't attempt to log into sites, and we don't access content that requires special permissions. If something isn't available to any person browsing the web normally, our system doesn't access it either.

### Respecting Rate Limits

We implement deliberate delays between search requests to avoid overwhelming servers. The two-second delay between searches is much slower than what's technically possible but is more respectful of the services we're using. In a production system, we would monitor for rate limit responses and back off if we receive them.

### Transparency

Our browser automation uses standard user agents and doesn't attempt to disguise itself. In a production deployment, we would add a custom user agent identifying ourselves clearly, perhaps something like "RiskProfileBot/1.0 (Data Enrichment System)". This allows website operators to identify our traffic and block it if they choose to.

### Data Minimization

We only extract and store information that's relevant to our stated purpose of risk profiling. We don't scrape entire web pages or collect personal information beyond what's needed. We focus on professional signals like job titles and company associations, not personal details like addresses or family information.

### Purpose Limitation

This system is designed for legitimate business purposes like risk assessment and due diligence. It should not be used for purposes like surveillance, harassment, or discrimination. Any deployment of this system should include clear policies about acceptable use.

### Error Transparency

When we can't find information about someone, we clearly note this in the output rather than making up data or leaving fields ambiguous. This transparency is important for downstream processes that might make decisions based on this data.

---

## Limitations & Tradeoffs

Building this system required making numerous tradeoffs between different desirable properties. Understanding these helps set appropriate expectations and guides future improvements.

### Accuracy vs Speed

We chose to process users sequentially rather than in parallel primarily to respect rate limits and avoid overwhelming search services. This makes the system slower but more reliable and more ethical. With five users and three queries each, the system takes roughly one to two minutes to complete. In a production system processing thousands of users, we would need to implement more sophisticated concurrency with careful rate limiting.

### Simplicity vs Sophistication

The extraction logic uses simple rule-based heuristics rather than machine learning or natural language processing. This makes the code easier to understand, debug, and maintain. It also avoids dependencies on external AI services. However, it means we miss nuances that a more sophisticated system would catch. For example, we might extract "Senior Engineer" when the actual title is "Senior Software Engineer", or we might miss titles phrased in unusual ways.

### Coverage vs Precision

We generate multiple queries to increase coverage, which means we cast a wide net to find as much information as possible. This increases our chances of finding something useful but also increases the chance of false positives. For example, if we're searching for "Michael Brown Microsoft", we might find articles about a different Michael Brown who happens to mention Microsoft. Our company verification logic helps filter these, but it's not perfect.

### Dependence on Search Engine Structure

The system relies on the current structure of Google's search results page. If Google changes their layout or class names, our extraction code will break. This is an inherent limitation of web scraping approaches. We've tried to make the extraction logic resilient with fallbacks and defensive programming, but some brittleness is unavoidable.

### No Historical Data

The system only captures a snapshot of current information. If someone changes jobs, we won't detect that unless we run the enrichment again. A production system might need to track changes over time or regularly re-enrich data.

### Limited Error Recovery

While we handle individual record failures gracefully, we don't have sophisticated error recovery for partial failures. If a search succeeds but we can't extract data from the results, we just note the failure and move on. A more sophisticated system might try alternative extraction strategies or flag the record for manual review.

---

## Future Improvements

If we had more time or this were a production system, there are many directions we could take to improve the capabilities and robustness.

### Concurrency and Performance

We could implement async or concurrent processing using Java's CompletableFuture or Spring's @Async support. This would allow us to search for multiple users simultaneously while still respecting rate limits through a token bucket or semaphore. We could batch searches to reduce overhead, processing groups of users together and reusing the browser session. We might implement caching of search results so that if we search for the same query multiple times, we can reuse the results rather than hitting the search engine again.

### Enhanced Extraction

We could integrate with a large language model API like Claude or GPT to better understand context and extract more nuanced information. The LLM could read search result snippets and identify job titles, companies, and other signals with much higher accuracy than our rule-based approach. We could implement named entity recognition using libraries like Stanford NLP to better identify people, organizations, and locations in text. We might build a machine learning classifier trained on examples of good versus poor extraction results to improve our confidence scoring.

### Additional Data Sources

Currently we only search Google, but we could add specialized searches on LinkedIn, company websites, or professional directories. We could integrate with APIs when available rather than scraping, which would be faster and more reliable. For example, LinkedIn has an API for partner applications. We could access public records like business registrations or professional licensing databases where appropriate and legal.

### Better Configuration

We could make the query generation strategy configurable, allowing users to define their own query templates. We could add different extraction profiles for different use cases, perhaps a "thorough" mode that runs more queries and a "fast" mode that only runs the most essential ones. We might support multiple search engines and automatically fall back if one is unavailable.

### Monitoring and Observability

For production use, we would add metrics collection using something like Micrometer or Prometheus. This would track things like searches per minute, extraction success rates, and average processing time per user. We would add health check endpoints that could be queried by orchestration systems. We might implement alerting for unusual conditions like very high failure rates or significant slowdowns.

### Data Quality

We could implement confidence scores for each piece of extracted information based on factors like how many sources agreed, how recent the information is, and whether it came from authoritative sources. We might add a review queue where low-confidence extractions are flagged for human verification. We could track the source of each piece of information so users can evaluate credibility themselves.

### Robustness

We could add circuit breakers that temporarily stop searching if we're getting too many failures, preventing us from wasting time on a broken connection. We might implement checkpointing so that if the system crashes partway through a large batch, we can resume from where we left off rather than starting over. We could add more sophisticated retry logic with exponential backoff and jitter.

---

## Troubleshooting

### Browser Driver Issues

If you see an error like "ChromeDriver not found" or "Cannot start Chrome", first verify that Google Chrome is installed on your system. If it is installed, try running `mvn clean install` again to ensure WebDriverManager can download the correct driver. Check if you're behind a corporate proxy that might be blocking WebDriverManager's download. If so, you may need to configure Maven proxy settings.

### Search Not Returning Results

If searches are executing but not finding any results, this is likely because Google's search result structure has changed. Run the application with `headless: false` to see what's actually happening in the browser. Look at what the search results page looks like. You may need to update the CSS selectors in the extractSearchResults method of SearchService to match Google's current structure. This is the main brittleness of the web scraping approach.

### Slow Performance

If the system is running very slowly, check your internet connection speed as network latency significantly affects browser automation. You can reduce the `delay-between-searches` setting if you're not concerned about rate limiting, though be careful not to set it too low. You might reduce `max-results-per-query` to process fewer results per search. In debugging mode with visible browser windows, performance is slower. Switch to headless mode for better performance.

### Out of Memory Errors

If you're processing many users and see out of memory errors, increase the JVM heap size by running with `java -Xmx2g -jar target/data-enrichment-1.0.0.jar` where 2g means 2 gigabytes. Process users in smaller batches by splitting your input CSV. Ensure you're running the latest version of Chrome, as older versions can have memory leaks.

### CSV Reading Errors

If the system can't read your input CSV, verify the file exists in the project root directory or wherever your configuration points to. Check that the CSV has the correct headers in the exact format shown in the sample. Make sure there are no special characters or encoding issues. Try opening the CSV in a text editor to see if there are any invisible characters or formatting problems.

---

## Project Structure

Here's how the code is organized to help you navigate and understand the system:

```
risk-profile-enrichment/
├── pom.xml                          # Maven project configuration
├── input.csv                        # Sample input file
├── output.csv                       # Generated output file
├── README.md                        # This file
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── riskprofile/
        │           ├── DataEnrichmentApplication.java    # Main entry point
        │           ├── config/
        │           │   └── AppConfig.java                # Configuration properties
        │           ├── model/
        │           │   ├── UserRecord.java               # Input data model
        │           │   ├── EnrichedUserRecord.java       # Output data model
        │           │   ├── SearchQuery.java              # Search query model
        │           │   └── SearchResult.java             # Search result model
        │           ├── service/
        │           │   ├── CsvService.java               # CSV reading/writing
        │           │   ├── QueryGenerationService.java   # Query creation
        │           │   ├── SearchService.java            # Web searching
        │           │   └── ExtractionService.java        # Data extraction
        │           └── orchestrator/
        │               └── EnrichmentOrchestrator.java   # Pipeline coordinator
        └── resources/
            └── application.yml                            # Application settings
```

---

## Summary

This data enrichment system demonstrates how to build a structured, professional automation pipeline using Spring Boot and browser automation. While the specific task is enriching user records with public information, the architectural patterns and design principles apply broadly to many data processing and automation scenarios.

The key takeaways from this implementation are the importance of separation of concerns, where each component has a single clear responsibility, the value of configuration over code, allowing behavior changes without code modifications, the necessity of ethical considerations in automated data gathering, the balance between sophistication and simplicity, choosing the right level of complexity for the task, and defensive programming, handling errors gracefully and providing clear feedback.

This system provides a solid foundation that could be extended in many directions depending on specific business needs. Whether that's adding more data sources, improving extraction accuracy, or scaling to handle larger volumes, the modular architecture makes such enhancements straightforward to implement.
