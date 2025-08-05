package com.medhir.Attendance.repository.newmodel;

import com.medhir.Attendance.model.newmodel.DateWiseAttendance;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DateWiseAttendanceRepository extends MongoRepository<DateWiseAttendance, String> {
    
    // Find by date
    Optional<DateWiseAttendance> findByYearAndMonthAndDay(int year, int month, int day);
    
    // Find by year and month
    List<DateWiseAttendance> findByYearAndMonth(int year, int month);
} 