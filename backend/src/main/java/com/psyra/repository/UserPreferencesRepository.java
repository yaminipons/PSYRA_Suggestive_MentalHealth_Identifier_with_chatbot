package com.psyra.repository;

import com.psyra.entity.UserPreferences;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UserPreferencesRepository extends MongoRepository<UserPreferences, String> {
    Optional<UserPreferences> findByUserId(String userId);
    void deleteByUserId(String userId);
}
