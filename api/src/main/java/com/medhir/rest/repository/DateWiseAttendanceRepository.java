package com.medhir.rest.repository;

import com.medhir.rest.model.DateWiseAttendance;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DateWiseAttendanceRepository extends MongoRepository<DateWiseAttendance, String> {
    
    Optional<DateWiseAttendance> findByYearAndMonthAndDay(int year, int month, int day);
    
    List<DateWiseAttendance> findByYearAndMonth(int year, int month);
    
    List<DateWiseAttendance> findByYear(int year);
} 