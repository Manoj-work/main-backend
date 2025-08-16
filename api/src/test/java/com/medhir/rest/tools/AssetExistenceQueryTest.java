package com.medhir.rest.tools;

import com.medhir.rest.model.assets.Asset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;

@SpringBootTest
public class AssetExistenceQueryTest {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    void checkAssetIdCaseInsensitive() {
        String target = "IT-lap-1001";
        Query query = new Query(Criteria.where("assetId").regex("^" + java.util.regex.Pattern.quote(target) + "$", "i"));
        List<Asset> results = mongoTemplate.find(query, Asset.class, "assets");

        System.out.println("---- Asset existence check (case-insensitive) ----");
        System.out.println("Querying assetId: " + target);
        System.out.println("Matches found: " + results.size());
        for (Asset a : results) {
            System.out.println("companyId=" + a.getCompanyId() + ", assetId=" + a.getAssetId() + ", id=" + a.getId());
        }
        System.out.println("-----------------------------------------------");
    }
}

