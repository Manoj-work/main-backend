package com.medhir.rest.controller.leave;

import com.medhir.rest.service.leave.LeaveExpirationJobService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/leave/expiration")
@Slf4j
public class LeaveExpirationController {

    @Autowired
    private LeaveExpirationJobService leaveExpirationJobService;

    /**
     * Manually trigger the leave expiration job for all companies
     */
    @PostMapping("/trigger")
    public ResponseEntity<?> triggerLeaveExpiration() {
        try {
            log.info("Manually triggering leave expiration job");
            leaveExpirationJobService.manuallyTriggerLeaveExpiration();
            return ResponseEntity.ok(Map.of("message", "Leave expiration job triggered successfully"));
        } catch (Exception e) {
            log.error("Error triggering leave expiration job: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to trigger leave expiration job"));
        }
    }

    /**
     * Manually trigger the leave expiration job for a specific company
     */
    @PostMapping("/trigger/{companyId}")
    public ResponseEntity<?> triggerLeaveExpirationForCompany(@PathVariable String companyId) {
        try {
            log.info("Manually triggering leave expiration job for company: {}", companyId);
            int expiredLeaves = leaveExpirationJobService.processCompanyLeavesManually(companyId);
            return ResponseEntity.ok(Map.of(
                "message", "Leave expiration job completed for company",
                "companyId", companyId,
                "expiredLeaves", expiredLeaves
            ));
        } catch (Exception e) {
            log.error("Error triggering leave expiration job for company {}: {}", companyId, e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to trigger leave expiration job for company"));
        }
    }
} 