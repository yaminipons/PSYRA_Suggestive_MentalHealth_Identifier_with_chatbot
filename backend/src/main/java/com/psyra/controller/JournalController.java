package com.psyra.controller;

import com.psyra.dto.JournalEntryDto;
import com.psyra.dto.JournalEntryRequest;
import com.psyra.service.JournalService;
import com.psyra.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoints for the private personal journal module.
 */
@RestController
@RequestMapping("/api/journal")
public class JournalController {

    private final JournalService journalService;

    public JournalController(JournalService journalService) {
        this.journalService = journalService;
    }

    @GetMapping("/prompts")
    public ResponseEntity<List<String>> getPrompts() {
        return ResponseEntity.ok(journalService.getPrompts());
    }

    @GetMapping
    public ResponseEntity<List<JournalEntryDto>> listEntries(
        @RequestParam(name = "sort", defaultValue = "desc") String sort,
        @RequestParam(name = "from", required = false) String from,
        @RequestParam(name = "to", required = false) String to
    ) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(journalService.listEntries(userId, sort, from, to));
    }

    @PostMapping
    public ResponseEntity<JournalEntryDto> createEntry(@Valid @RequestBody JournalEntryRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(journalService.createEntry(userId, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<JournalEntryDto> updateEntry(
        @PathVariable("id") String id,
        @Valid @RequestBody JournalEntryRequest request
    ) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(journalService.updateEntry(userId, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEntry(@PathVariable("id") String id) {
        String userId = SecurityUtils.getCurrentUserId();
        journalService.deleteEntry(userId, id);
        return ResponseEntity.noContent().build();
    }
}
