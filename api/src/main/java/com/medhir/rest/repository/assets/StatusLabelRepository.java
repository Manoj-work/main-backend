package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.StatusLabel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StatusLabelRepository extends MongoRepository<StatusLabel, String> {
    Optional<StatusLabel> findByStatusLabelId(String statusLabelId);
    long deleteByStatusLabelId(String statusLabelId);
} 