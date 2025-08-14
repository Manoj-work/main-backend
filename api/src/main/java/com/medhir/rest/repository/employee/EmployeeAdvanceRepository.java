package com.medhir.rest.repository.employee;

import com.medhir.rest.model.employee.EmployeeAdvance;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeAdvanceRepository extends MongoRepository<EmployeeAdvance, String> {

    /**
     * Find advance details for a specific employee in a specific month and year
     */
    Optional<EmployeeAdvance> findByEmployeeIdAndMonthAndYear(String employeeId, int month, int year);

    /**
     * Find all advance details for a specific month and year
     */
    List<EmployeeAdvance> findByMonthAndYear(int month, int year);

    /**
     * Find all advance details for a specific company, month and year
     */
    List<EmployeeAdvance> findByCompanyIdAndMonthAndYear(String companyId, int month, int year);

    /**
     * Find all advance details for a specific employee
     */
    List<EmployeeAdvance> findByEmployeeId(String employeeId);

    /**
     * Find all advance details for a specific employee in a specific year
     */
    List<EmployeeAdvance> findByEmployeeIdAndYear(String employeeId, int year);

    /**
     * Check if advance details exist for a specific employee in a specific month and year
     */
    boolean existsByEmployeeIdAndMonthAndYear(String employeeId, int month, int year);

    /**
     * Custom query to find advance details with additional filtering
     */
    @Query("{'employeeId': ?0, 'month': ?1, 'year': ?2}")
    Optional<EmployeeAdvance> findAdvanceByEmployeeAndPeriod(String employeeId, int month, int year);

    /**
     * Custom query to find all advances for a company in a specific month and year
     * This assumes employeeId contains company information or you can join with employee data
     */
    @Query("{'month': ?0, 'year': ?1}")
    List<EmployeeAdvance> findAllAdvancesForMonth(int month, int year);

    /**
     * Delete advance details for a specific employee for a given month and year
     */
    void deleteByEmployeeIdAndMonthAndYear(String employeeId, int month, int year);

    /**
     * Find the most recent advance for an employee before a given month and year
     */
    @Query("{'employeeId': ?0, $or: [{'year': {$lt: ?2}}, {'year': ?2, 'month': {$lt: ?1}}]}")
    List<EmployeeAdvance> findAdvancesBeforeMonth(String employeeId, int month, int year);

    /**
     * Find the most recent advance for an employee before a given month and year, sorted by most recent first
     */
    @Query("{'employeeId': ?0, $or: [{'year': {$lt: ?2}}, {'year': ?2, 'month': {$lt: ?1}}]}")
    List<EmployeeAdvance> findAdvancesBeforeMonthOrderByDateDesc(String employeeId, int month, int year);
}
