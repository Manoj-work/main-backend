package com.medhir.Attendance.repository;

import com.medhir.Attendance.model.DailyAttendance;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DailyAttendanceRepository extends MongoRepository<DailyAttendance, String> {

    boolean existsByEmployeeId(String employeeId);



    Optional<DailyAttendance> findByEmployeeIdAndDateEpoch(String employeeId, long todayEpoch);

    List<DailyAttendance> findByEmployeeIdInAndDateEpoch(List<String> teamMembers, long todayEpoch);

    @Query("{ 'employeeId': ?0, 'dateEpoch': { $gte: ?1, $lte: ?2 } }")
    List<DailyAttendance> findByEmployeeIdAndDateEpochInclusive(String employeeId, long startEpoch, long endEpoch);


}
