package com.riskprofile.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRecord {
    
    /**
     * Unique identifier for this user record
     */
    private String id;
    
    /**
     * Full name of the person (e.g., "John Smith")
     */
    private String fullName;
    
    /**
     * Company where the person works (e.g., "UPS")
     */
    private String company;
    
    /**
     * Geographic location (e.g., "Texas")
     */
    private String location;
    
    /**
     * Validates whether this record has the minimum required data
     * to perform enrichment.
     * 
     * @return true if the record has at least a name, false otherwise
     */
    public boolean isValid() {
        return fullName != null && !fullName.trim().isEmpty();
    }
    
    /**
     * Creates a human-readable description of this record for logging.
     * 
     * @return a formatted string describing this user
     */
    public String getDescription() {
        return String.format("User[id=%s, name=%s, company=%s, location=%s]", 
            id, fullName, company, location);
    }
}
