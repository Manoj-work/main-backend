package com.medhir.rest.repository.attendance;

import com.medhir.rest.model.attendance.DateWiseAttendance;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DateWiseAttendanceRepository extends MongoRepository<DateWiseAttendance, String> {


    /**
     * Find attendance for a specific date
     */
    Optional<DateWiseAttendance> findByYearAndMonthAndDay(int year, int month, int day);
    
    /**
     * Find all attendance records for a specific month
     */
    List<DateWiseAttendance> findByYearAndMonth(int year, int month);
    
    /**
     * Find attendance for a specific date range
     */
    List<DateWiseAttendance> findByYearAndMonthAndDayBetween(int year, int month, int startDay, int endDay);
} 