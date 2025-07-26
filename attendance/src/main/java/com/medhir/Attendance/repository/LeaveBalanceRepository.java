package com.medhir.Attendance.repository;

import com.medhir.Attendance.model.LeaveBalance;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LeaveBalanceRepository extends MongoRepository<LeaveBalance, String> {
    Optional<LeaveBalance> findByEmployeeIdAndMonthAndYear(String employeeId, String month, int year);
    Optional<LeaveBalance> findByEmployeeIdAndNumericMonthAndYear(String employeeId, int numericMonth, int year);
} 