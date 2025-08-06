package com.medhir.rest.repository.payroll;

import com.medhir.rest.model.payroll.PayrollGenerationStatusModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PayrollGenerationStatusRepository extends MongoRepository<PayrollGenerationStatusModel, String> {
    
    Optional<PayrollGenerationStatusModel> findByCompanyIdAndYearAndMonth(String companyId, int year, int month);
    
    boolean existsByCompanyIdAndYearAndMonthAndStatus(String companyId, int year, int month, String status);
} 