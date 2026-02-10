package com.riskprofile.service;

import com.riskprofile.model.EnrichedUserRecord;
import com.riskprofile.model.UserRecord;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;


@Service
@Slf4j
public class CsvService {
    
    /**
     * Reads user records from a CSV file.
     * 
     * The CSV format we expect:
     * - Header row with: id, full_name, company, location
     * - Data rows following the header
     * 
     * This method is defensive about missing or malformed data. If a row
     * is invalid, we log a warning and skip it rather than crashing the
     * entire process.
     * 
     * @param filePath path to the input CSV file
     * @return list of UserRecord objects parsed from the CSV
     * @throws IOException if the file cannot be read
     */
    public List<UserRecord> readInputCsv(String filePath) throws IOException {
        List<UserRecord> users = new ArrayList<>();
        
        log.info("Reading input CSV from: {}", filePath);
        
        try (Reader reader = new FileReader(filePath);
             CSVParser csvParser = new CSVParser(reader, 
                     CSVFormat.DEFAULT.builder()
                             .setHeader()  // Use first row as header
                             .setSkipHeaderRecord(true)  // Skip the header row when reading data
                             .setIgnoreEmptyLines(true)
                             .setTrim(true)  // Trim whitespace from values
                             .build())) {
            
            for (CSVRecord record : csvParser) {
                try {
                    UserRecord user = UserRecord.builder()
                            .id(getFieldSafely(record, "id"))
                            .fullName(getFieldSafely(record, "full_name"))
                            .company(getFieldSafely(record, "company"))
                            .location(getFieldSafely(record, "location"))
                            .build();
                    
                    // Only add valid records
                    if (user.isValid()) {
                        users.add(user);
                        log.debug("Parsed user record: {}", user.getDescription());
                    } else {
                        log.warn("Skipping invalid record at line {}: missing required fields", 
                                record.getRecordNumber());
                    }
                    
                } catch (Exception e) {
                    log.error("Error parsing record at line {}: {}", 
                            record.getRecordNumber(), e.getMessage());
                }
            }
        }
        
        log.info("Successfully read {} valid user records", users.size());
        return users;
    }
    
    /**
     * Writes enriched user records to a CSV file.
     * 
     * The output CSV format:
     * - Header: id, full_name, company_confirmed, job_title, profile_urls, mentions_count
     * - One row per enriched record
     * 
     * @param filePath path to the output CSV file
     * @param enrichedRecords list of enriched records to write
     * @throws IOException if the file cannot be written
     */
    public void writeOutputCsv(String filePath, List<EnrichedUserRecord> enrichedRecords) 
            throws IOException {
        
        log.info("Writing output CSV to: {}", filePath);
        
        try (FileWriter writer = new FileWriter(filePath);
             CSVPrinter csvPrinter = new CSVPrinter(writer, 
                     CSVFormat.DEFAULT.builder()
                             .setHeader("id", "full_name", "company_confirmed", 
                                       "job_title", "profile_urls", "mentions_count", "notes")
                             .build())) {
            
            for (EnrichedUserRecord record : enrichedRecords) {
                csvPrinter.printRecord(
                        record.getId(),
                        record.getFullName(),
                        record.isCompanyConfirmed(),
                        record.getJobTitle() != null ? record.getJobTitle() : "",
                        record.getProfileUrlsAsString(),
                        record.getMentionsCount(),
                        record.getNotes() != null ? record.getNotes() : ""
                );
            }
            
            csvPrinter.flush();
        }
        
        log.info("Successfully wrote {} enriched records", enrichedRecords.size());
    }
    
    /**
     * Safely retrieves a field value from a CSV record.
     * Returns empty string if the field doesn't exist or is null.
     * 
     * This defensive approach prevents crashes from malformed CSV files.
     * 
     * @param record the CSV record
     * @param fieldName the name of the field to retrieve
     * @return the field value or empty string if not found
     */
    private String getFieldSafely(CSVRecord record, String fieldName) {
        try {
            String value = record.get(fieldName);
            return value != null ? value.trim() : "";
        } catch (IllegalArgumentException e) {
            // Field doesn't exist in the CSV
            log.debug("Field '{}' not found in CSV record", fieldName);
            return "";
        }
    }
}
