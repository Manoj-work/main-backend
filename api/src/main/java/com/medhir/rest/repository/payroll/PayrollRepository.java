package com.medhir.rest.repository.payroll;

import com.medhir.rest.model.payroll.PayrollModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayrollRepository extends MongoRepository<PayrollModel, String> {
    Optional<PayrollModel> findByCompanyIdAndEmployeeIdAndYearAndMonth(String companyId, String employeeId, int year, int month);

    List<PayrollModel> findByCompanyIdAndYearAndMonthAndEmployeeIdIn(String companyId, int year, int month, List<String> employeeIds);
    
    List<PayrollModel> findByCompanyIdAndYearAndMonth(String companyId, int year, int month);
    
    // New methods for payslip management
    List<PayrollModel> findByEmployeeId(String employeeId);
    
    Optional<PayrollModel> findByEmployeeIdAndYearAndMonth(String employeeId, int year, int month);
    
    // Method to find sent payslips for an employee
    List<PayrollModel> findByEmployeeIdAndSendPayslipsTrue(String employeeId);
}
