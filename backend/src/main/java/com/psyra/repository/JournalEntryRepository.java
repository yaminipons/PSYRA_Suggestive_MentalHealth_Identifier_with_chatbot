package com.psyra.repository;

import com.psyra.entity.JournalEntry;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface JournalEntryRepository extends MongoRepository<JournalEntry, String> {
    List<JournalEntry> findByUserId(String userId, Sort sort);
    List<JournalEntry> findByUserIdAndCreatedAtBetween(String userId, Instant start, Instant end, Sort sort);
    Optional<JournalEntry> findByJournalIdAndUserId(String journalId, String userId);
    void deleteByUserId(String userId);
}
