package com.medhir.rest.repository.attendance;

import com.medhir.rest.model.attendance.EmployeeAttendanceSummary;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmployeeAttendanceSummaryRepository extends MongoRepository<EmployeeAttendanceSummary, String> {
    Optional<EmployeeAttendanceSummary> findByEmployeeId(String employeeId);
}

