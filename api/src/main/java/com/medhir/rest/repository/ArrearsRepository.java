package com.medhir.rest.repository;

import com.medhir.rest.model.Arrears;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArrearsRepository extends MongoRepository<Arrears, String> {
    
    List<Arrears> findByEmployeeIdOrderByYearDescMonthDesc(String employeeId);
    
    List<Arrears> findByCompanyIdAndMonthAndYearOrderByEmployeeId(String companyId, Integer month, Integer year);
    
    Optional<Arrears> findByEmployeeIdAndCompanyIdAndMonthAndYear(String employeeId, String companyId, Integer month, Integer year);
    
    List<Arrears> findByCompanyIdOrderByYearDescMonthDescEmployeeId(String companyId);
    
    boolean existsByEmployeeIdAndCompanyIdAndMonthAndYear(String employeeId, String companyId, Integer month, Integer year);
}
