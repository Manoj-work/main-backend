package com.medhir.rest.repository.settings;

import com.medhir.rest.model.settings.PublicHolidayModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PublicHolidayRepository extends MongoRepository<PublicHolidayModel, String> {

    boolean existsByHolidayName(String holidayName);

    boolean existsByDate(LocalDate date);

    Optional<PublicHolidayModel> findByHolidayId(String holidayId);
    List<PublicHolidayModel> findByCompanyId(String companyId);

    boolean existsByCompanyIdAndHolidayName(String companyId, String holidayName);
    boolean existsByCompanyIdAndDate(String companyId, LocalDate date);
}