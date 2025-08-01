package com.medhir.Attendance.repository;

import com.medhir.Attendance.model.PublicHolidayModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PublicHolidayRepository extends MongoRepository<PublicHolidayModel, String> {
    List<PublicHolidayModel> findByCompanyId(String companyId);
    
    @Query("{ 'companyId': ?0, 'date': { '$gte': ?1, '$lte': ?2 } }")
    List<PublicHolidayModel> findByCompanyIdAndDateBetween(String companyId, LocalDate startDate, LocalDate endDate);
}