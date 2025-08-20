package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.StatusLabel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StatusLabelRepository extends MongoRepository<StatusLabel, String> {
    
    Optional<StatusLabel> findByStatusLabelId(String statusLabelId);
    
    Optional<StatusLabel> findByStatusLabelIdAndCompanyId(String statusLabelId, String companyId);
    
    List<StatusLabel> findByCompanyIdAndIsActiveTrueOrderBySortOrderAsc(String companyId);
    
    List<StatusLabel> findByCompanyId(String companyId);
    
    List<StatusLabel> findByCompanyIdAndIsSystemDefaultTrue(String companyId);
    
    boolean existsByCompanyIdAndName(String companyId, String name);
    
    long deleteByStatusLabelId(String statusLabelId);
    
    long deleteByCompanyIdAndStatusLabelId(String companyId, String statusLabelId);
} 