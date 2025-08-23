package com.medhir.Attendance.service;

import com.medhir.Attendance.exception.PayrollFreezeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

@Service
@Slf4j
public class PayrollFreezeClientService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${api.base.url}")
    private String apiBaseUrl;

    /**
     * Check if payroll is frozen for a specific company, year, and month
     * @param companyId Company ID
     * @param year Year
     * @param month Month
     * @return true if frozen, false if not frozen
     * @throws PayrollFreezeException if payroll is frozen
     */
    public boolean checkPayrollFreezeStatus(String companyId, int year, int month) {
        try {
            String url = String.format("%s/api/payroll-freeze-status/check/%s/%d/%d", 
                apiBaseUrl, companyId, year, month);
            
            log.info("Checking payroll freeze status for company: {}, year: {}, month: {}", 
                companyId, year, month);
            
            Boolean isFrozen = restTemplate.getForObject(url, Boolean.class);
            
            if (isFrozen == null) {
                log.warn("Received null response from payroll freeze API for company: {}, year: {}, month: {}", 
                    companyId, year, month);
                return false; // Default to not frozen if API returns null
            }
            
            if (isFrozen) {
                log.warn("Payroll is frozen for company: {}, year: {}, month: {}", companyId, year, month);
                throw new PayrollFreezeException(
                    String.format("Cannot update attendance - payroll is frozen for %s %d", 
                        getMonthName(month), year)
                );
            }
            
            log.info("Payroll is not frozen for company: {}, year: {}, month: {}", companyId, year, month);
            return false;
            
        } catch (HttpClientErrorException e) {
            log.error("HTTP error checking payroll freeze status for company: {}, year: {}, month: {}: {}", 
                companyId, year, month, e.getMessage());
            // If there's an HTTP error, we'll allow the operation to proceed
            // This prevents attendance updates from being blocked due to API issues
            return false;
        } catch (ResourceAccessException e) {
            log.error("Connection error checking payroll freeze status for company: {}, year: {}, month: {}: {}", 
                companyId, year, month, e.getMessage());
            // If there's a connection error, we'll allow the operation to proceed
            // This prevents attendance updates from being blocked due to network issues
            return false;
        } catch (PayrollFreezeException e) {
            // Re-throw our custom exception for frozen payroll
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error checking payroll freeze status for company: {}, year: {}, month: {}: {}", 
                companyId, year, month, e.getMessage());
            // If there's an unexpected error, we'll allow the operation to proceed
            // This prevents attendance updates from being blocked due to unknown issues
            return false;
        }
    }

    /**
     * Get month name from month number
     */
    private String getMonthName(int month) {
        switch (month) {
            case 1: return "January";
            case 2: return "February";
            case 3: return "March";
            case 4: return "April";
            case 5: return "May";
            case 6: return "June";
            case 7: return "July";
            case 8: return "August";
            case 9: return "September";
            case 10: return "October";
            case 11: return "November";
            case 12: return "December";
            default: throw new IllegalArgumentException("Invalid month: " + month);
        }
    }
}
