package com.medhir.rest.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.convert.DbRefResolver;
import org.springframework.data.mongodb.core.convert.DefaultDbRefResolver;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

/**
 * Mongo configuration to allow Map keys containing dots by replacing them during persistence.
 * This prevents errors like: "Map key ... contains dots but no replacement was configured".
 *
 * The replacement is reversible on reads.
 */
@Configuration
public class MongoConfig {

    // Use a rare Unicode fullwidth period to avoid collisions with common characters
    private static final String MAP_KEY_DOT_REPLACEMENT = "﹒"; // U+FE52

    @Bean
    public MappingMongoConverter mappingMongoConverter(
            MongoDatabaseFactory mongoDatabaseFactory,
            MongoCustomConversions mongoCustomConversions,
            MongoMappingContext mongoMappingContext) {

        DbRefResolver dbRefResolver = new DefaultDbRefResolver(mongoDatabaseFactory);
        MappingMongoConverter mappingMongoConverter = new MappingMongoConverter(dbRefResolver, mongoMappingContext);
        mappingMongoConverter.setCustomConversions(mongoCustomConversions);

        // Replace dots in Map keys when writing to Mongo; reverse on read
        mappingMongoConverter.setMapKeyDotReplacement(MAP_KEY_DOT_REPLACEMENT);
        mappingMongoConverter.afterPropertiesSet();
        return mappingMongoConverter;
    }
}

