package com.medhir.rest.model.settings;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Document(collection = "company_payroll_freeze_status")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompanyPayrollFreezeStatus {

    @Id
    @JsonIgnore
    private String id;

    @NotBlank(message = "Company ID is required")
    @Indexed(unique = true)
    private String companyId;

    // Direct map: year -> month -> freeze status
    // 2024 -> {1: false, 2: false, 3: true, ...}
    private Map<Integer, Map<Integer, Boolean>> freezeStatus = new HashMap<>();

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // Helper method to check if payroll is frozen for a specific year and month
    public boolean isPayrollFrozen(Integer year, Integer month) {
        Map<Integer, Boolean> monthlyStatus = freezeStatus.get(year);
        if (monthlyStatus != null) {
            return monthlyStatus.getOrDefault(month, false);
        }
        return false; // Default to not frozen if year doesn't exist
    }

    // Helper method to set freeze status for a specific year and month
    public void setYearMonthFreezeStatus(Integer year, Integer month, Boolean isFrozen) {
        if (month >= 1 && month <= 12 && year >= 1900) {
            freezeStatus.computeIfAbsent(year, k -> new HashMap<>())
                .put(month, isFrozen);
        }
    }

    // Helper method to get all freeze statuses
    public Map<Integer, Map<Integer, Boolean>> getAllFreezeStatuses() {
        return new HashMap<>(freezeStatus);
    }

    // Helper method to get freeze statuses for a specific year
    public Map<Integer, Boolean> getFreezeStatusesForYear(Integer year) {
        return freezeStatus.getOrDefault(year, new HashMap<>());
    }

    // Helper method to check if year exists
    public boolean hasYear(Integer year) {
        return freezeStatus.containsKey(year);
    }
}
