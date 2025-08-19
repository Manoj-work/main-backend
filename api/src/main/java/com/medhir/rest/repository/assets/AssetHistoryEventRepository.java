package com.medhir.rest.repository.assets;

import com.medhir.rest.model.assets.AssetHistoryEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AssetHistoryEventRepository extends MongoRepository<AssetHistoryEvent, String> {
    List<AssetHistoryEvent> findByCompanyIdAndAssetIdOrderByTimestampAsc(String companyId, String assetId);
}

