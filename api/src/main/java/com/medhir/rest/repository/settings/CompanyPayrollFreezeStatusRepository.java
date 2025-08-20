package com.medhir.rest.repository.settings;

import com.medhir.rest.model.settings.CompanyPayrollFreezeStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CompanyPayrollFreezeStatusRepository extends MongoRepository<CompanyPayrollFreezeStatus, String> {
    
    // Find by company ID
    Optional<CompanyPayrollFreezeStatus> findByCompanyId(String companyId);
    
    // Check if exists by company ID
    boolean existsByCompanyId(String companyId);
    
    // Get specific year/month status using projection (most efficient)
    @Query(value = "{'companyId': ?0}", fields = "{'freezeStatus.?1.?2': 1}")
    Optional<CompanyPayrollFreezeStatus> findByCompanyIdAndYearAndMonth(
        String companyId, Integer year, Integer month);
    
    // Get all months for a specific year
    @Query(value = "{'companyId': ?0}", fields = "{'freezeStatus.?1': 1}")
    Optional<CompanyPayrollFreezeStatus> findByCompanyIdAndYear(String companyId, Integer year);
    
    // Get all freeze statuses for a company
    @Query(value = "{'companyId': ?0}", fields = "{'freezeStatus': 1}")
    Optional<CompanyPayrollFreezeStatus> findFreezeStatusesByCompanyId(String companyId);
}
