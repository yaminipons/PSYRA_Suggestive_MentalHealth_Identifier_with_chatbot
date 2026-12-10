package com.psyra.service;

import com.psyra.dto.JournalEntryDto;
import com.psyra.dto.JournalEntryRequest;
import com.psyra.entity.JournalEntry;
import com.psyra.entity.User;
import com.psyra.exception.BadRequestException;
import com.psyra.exception.ResourceNotFoundException;
import com.psyra.repository.JournalEntryRepository;
import com.psyra.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Manages personal journal CRUD operations in MongoDB strictly scoped to the authenticated user.
 */
@Service
public class JournalService {

    private static final List<String> PROMPTS = List.of(
        "What made you smile today?",
        "What is one thing you are grateful for?",
        "What has been on your mind recently?",
        "What would you like to let go of?",
        "What is one small thing you can do for yourself today?"
    );

    private final JournalEntryRepository journalRepository;
    private final UserRepository userRepository;

    public JournalService(JournalEntryRepository journalRepository, UserRepository userRepository) {
        this.journalRepository = journalRepository;
        this.userRepository = userRepository;
    }

    public List<String> getPrompts() {
        return PROMPTS;
    }

    public List<JournalEntryDto> listEntries(String userId, String sortDirection, String fromDate, String toDate) {
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = Sort.by(direction, "createdAt");

        List<JournalEntry> entries;
        if ((fromDate != null && !fromDate.isBlank()) || (toDate != null && !toDate.isBlank())) {
            Instant start = parseStartDate(fromDate);
            Instant end = parseEndDate(toDate);
            if (start.isAfter(end)) {
                throw new BadRequestException("The 'from' date cannot be after the 'to' date.");
            }
            entries = journalRepository.findByUserIdAndCreatedAtBetween(userId, start, end, sort);
        } else {
            entries = journalRepository.findByUserId(userId, sort);
        }

        return entries.stream().map(this::toDto).toList();
    }

    public JournalEntryDto createEntry(String userId, JournalEntryRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        JournalEntry entry = new JournalEntry();
        entry.setUserId(user.getUserId());
        entry.setTitle(request.title().trim());
        entry.setContent(request.content().trim());
        Instant now = Instant.now();
        entry.setCreatedAt(now);
        entry.setUpdatedAt(now);

        JournalEntry saved = journalRepository.save(entry);
        return toDto(saved);
    }

    public JournalEntryDto updateEntry(String userId, String journalId, JournalEntryRequest request) {
        JournalEntry entry = journalRepository.findByJournalIdAndUserId(journalId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found."));

        entry.setTitle(request.title().trim());
        entry.setContent(request.content().trim());
        entry.setUpdatedAt(Instant.now());

        JournalEntry saved = journalRepository.save(entry);
        return toDto(saved);
    }

    public void deleteEntry(String userId, String journalId) {
        JournalEntry entry = journalRepository.findByJournalIdAndUserId(journalId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found."));
        journalRepository.delete(entry);
    }

    private Instant parseStartDate(String fromDate) {
        if (fromDate == null || fromDate.isBlank()) {
            return Instant.EPOCH;
        }
        try {
            return LocalDate.parse(fromDate.trim()).atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Invalid 'from' date format. Expected YYYY-MM-DD.");
        }
    }

    private Instant parseEndDate(String toDate) {
        if (toDate == null || toDate.isBlank()) {
            return Instant.now().plusSeconds(86400);
        }
        try {
            return LocalDate.parse(toDate.trim()).plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Invalid 'to' date format. Expected YYYY-MM-DD.");
        }
    }

    private JournalEntryDto toDto(JournalEntry entry) {
        return new JournalEntryDto(
            entry.getJournalId(),
            entry.getTitle(),
            entry.getContent(),
            entry.getCreatedAt(),
            entry.getUpdatedAt()
        );
    }
}
