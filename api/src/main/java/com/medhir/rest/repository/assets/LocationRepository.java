package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.Location;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LocationRepository extends MongoRepository<Location, String> {
    
    Optional<Location> findByLocationId(String locationId);
    
    Optional<Location> findByLocationIdAndCompanyId(String locationId, String companyId);
    
    List<Location> findByCompanyIdAndIsActiveTrue(String companyId);
    
    List<Location> findByCompanyId(String companyId);
    
    boolean existsByCompanyIdAndName(String companyId, String name);
    
    void deleteByLocationId(String locationId);
    
    long deleteByCompanyIdAndLocationId(String companyId, String locationId);
} 