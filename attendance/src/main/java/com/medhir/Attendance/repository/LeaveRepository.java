package com.medhir.Attendance.repository;

import com.medhir.Attendance.model.LeaveModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface LeaveRepository extends MongoRepository<LeaveModel, String> {
    
    // Find by leave ID
    Optional<LeaveModel> findByLeaveId(String leaveId);
    
    // Find all approved leaves for an employee
    @Query("{ 'employeeId': ?0, 'status': 'Approved' }")
    List<LeaveModel> findByEmployeeIdAndStatusApproved(String employeeId);
    
    // Alternative query to find approved leaves (case-insensitive status)
    @Query("{ 'employeeId': ?0, 'status': { $regex: '^Approved$', $options: 'i' } }")
    List<LeaveModel> findByEmployeeIdAndStatusApprovedCaseInsensitive(String employeeId);
    
    // Debug query to find any leaves for employee
    @Query("{ 'employeeId': ?0 }")
    List<LeaveModel> findByEmployeeId(String employeeId);
    
    // Find approved leaves for an employee in a date range
    @Query("{ 'employeeId': ?0, 'status': 'Approved', 'leaveDates': { $gte: ?1, $lte: ?2 } }")
    List<LeaveModel> findByEmployeeIdAndStatusAndLeaveDatesBetween(String employeeId, java.util.Date startDate, java.util.Date endDate);
} 