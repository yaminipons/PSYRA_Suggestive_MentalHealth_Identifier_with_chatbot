package com.psyra.repository;

import com.psyra.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class PsyraRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AssessmentRepository assessmentRepository;

    @Autowired
    private JournalEntryRepository journalEntryRepository;

    @Test
    void duplicateEmailConstraintPreventsDuplicateUsers() {
        User first = new User();
        first.setFullName("Maya Lin");
        first.setEmail("maya@example.com");
        first.setPassword("$2a$12$hashedpasswordvalue");
        userRepository.saveAndFlush(first);

        User duplicate = new User();
        duplicate.setFullName("Maya Duplicate");
        duplicate.setEmail("maya@example.com");
        duplicate.setPassword("$2a$12$otherhash");

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void assessmentAndJournalRecordsAreScopedPerUser() {
        User alice = new User();
        alice.setFullName("Alice");
        alice.setEmail("alice@example.com");
        alice.setPassword("$2a$12$hash");
        alice = userRepository.save(alice);

        User bob = new User();
        bob.setFullName("Bob");
        bob.setEmail("bob@example.com");
        bob.setPassword("$2a$12$hash");
        bob = userRepository.save(bob);

        Assessment a1 = new Assessment();
        a1.setUser(alice);
        a1.setEmotionCategory(EmotionCategory.HAPPY);
        a1.setTotalScore(23);
        AssessmentAnswer ans = new AssessmentAnswer();
        ans.setQuestionNumber(1);
        ans.setSelectedOption("A");
        ans.setAnswerScore(5);
        a1.addAnswer(ans);
        assessmentRepository.save(a1);

        JournalEntry j1 = new JournalEntry();
        j1.setUser(alice);
        j1.setTitle("Alice Note");
        j1.setContent("Felt grateful today.");
        journalEntryRepository.save(j1);

        List<Assessment> bobAssessments = assessmentRepository.findByUserUserIdOrderByCreatedAtDesc(bob.getUserId());
        List<JournalEntry> bobJournals = journalEntryRepository.findByUserUserId(bob.getUserId(), Sort.unsorted());

        assertThat(bobAssessments).isEmpty();
        assertThat(bobJournals).isEmpty();
        assertThat(assessmentRepository.findByUserUserIdOrderByCreatedAtDesc(alice.getUserId())).hasSize(1);
        assertThat(journalEntryRepository.findByUserUserId(alice.getUserId(), Sort.unsorted())).hasSize(1);
    }
}
