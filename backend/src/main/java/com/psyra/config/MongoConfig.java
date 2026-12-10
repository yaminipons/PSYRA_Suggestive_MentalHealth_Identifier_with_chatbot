package com.psyra.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

/**
 * Enables automatic auditing (@CreatedDate / @LastModifiedDate) for MongoDB documents.
 */
@Configuration
@EnableMongoAuditing
public class MongoConfig {
}
