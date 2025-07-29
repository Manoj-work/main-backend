package com.medhir.rest.repository.attendance;

import com.medhir.rest.model.attendance.AttendanceSummaryModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AttendanceRepository extends MongoRepository<AttendanceSummaryModel, String> {
    Optional<AttendanceSummaryModel> findByEmployeeId(String employeeId);
}

