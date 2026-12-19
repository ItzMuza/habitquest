package com.habitquest.service;

import com.habitquest.api.BadRequestException;
import com.habitquest.api.dto.AchievementDto;
import com.habitquest.api.dto.ItemDtos.ItemDropDto;
import com.habitquest.api.dto.QuizDtos.*;
import com.habitquest.model.*;
import com.habitquest.repository.QuizAttemptRepository;
import com.habitquest.repository.QuizQuestionRepository;
import com.habitquest.repository.UserBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * The quiz that proves a book was really read. Five random questions from the book's pool;
 * the number of correct answers decides the medal.
 */
@Service
@RequiredArgsConstructor
public class QuizService {

    public static final int QUESTIONS_PER_QUIZ = 5;
    /** After a quiz without a medal the user has to wait a little, so answers cannot be brute-forced. */
    public static final int RETRY_COOLDOWN_MINUTES = 5;

    private final UserBookRepository userBookRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizAttemptRepository attemptRepository;
    private final UserService userService;
    private final AchievementService achievementService;
    private final ItemService itemService;

    // ---------- Start ----------

    @Transactional(readOnly = true)
    public QuizDto start(AppUser user, Long userBookId) {
        UserBook ub = ownedFinished(user, userBookId);
        ensureCanTake(user, ub);

        List<QuizQuestion> pool = new ArrayList<>(questionRepository.findByBookId(ub.getBook().getId()));
        if (pool.size() < QUESTIONS_PER_QUIZ) {
            throw new IllegalStateException("There is no quiz for this book yet");
        }
        Collections.shuffle(pool);
        List<QuestionDto> questions = pool.subList(0, QUESTIONS_PER_QUIZ).stream()
                .map(this::toDto)
                .toList();

        Book b = ub.getBook();
        return new QuizDto(ub.getId(), b.getTitle(), b.getAuthor(), b.getCoverColor(),
                QUESTIONS_PER_QUIZ, questions);
    }

    // ---------- Submit ----------

    @Transactional
    public QuizResultDto submit(AppUser user, Long userBookId, List<AnswerDto> answers) {
        UserBook ub = ownedFinished(user, userBookId);
        ensureCanTake(user, ub);

        if (answers == null || answers.size() != QUESTIONS_PER_QUIZ) {
            throw new BadRequestException("Answer all " + QUESTIONS_PER_QUIZ + " questions");
        }
        Map<Long, QuizQuestion> pool = new HashMap<>();
        questionRepository.findByBookId(ub.getBook().getId()).forEach(q -> pool.put(q.getId(), q));

        Set<Long> seen = new HashSet<>();
        int correct = 0;
        List<ReviewDto> review = new ArrayList<>();
        List<QuizQuestion> asked = new ArrayList<>();
        List<AnswerDto> given = new ArrayList<>();
        for (AnswerDto a : answers) {
            QuizQuestion q = a == null || a.questionId() == null ? null : pool.get(a.questionId());
            if (q == null || !seen.add(q.getId())) {
                throw new BadRequestException("These answers do not belong to this quiz");
            }
            Integer picked = a.optionId();
            if (picked != null && (picked < 0 || picked >= q.getOptions().size())) {
                throw new BadRequestException("Unknown answer option");
            }
            asked.add(q);
            given.add(a);
            if (picked != null && picked == q.getCorrectIndex()) correct++;
        }

        Medal medal = Medal.forScore(correct, QUESTIONS_PER_QUIZ);
        int xp = 0;
        if (medal != null) {
            xp = medal.getXpReward();
            ub.setMedal(medal);
            ub.setMedalAt(LocalDate.now());
            userBookRepository.save(ub);
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setUser(user);
        attempt.setUserBook(ub);
        attempt.setCorrectCount(correct);
        attempt.setTotalQuestions(QUESTIONS_PER_QUIZ);
        attempt.setMedal(medal);
        attempt.setXpAwarded(xp);
        attemptRepository.save(attempt);

        if (xp > 0) {
            userService.addXp(user.getId(), xp);
        }

        for (int i = 0; i < asked.size(); i++) {
            QuizQuestion q = asked.get(i);
            Integer picked = given.get(i).optionId();
            boolean ok = picked != null && picked == q.getCorrectIndex();
            review.add(new ReviewDto(q.getId(), q.getText(), ok, picked,
                    medal != null ? q.getCorrectIndex() : null, optionsInOrder(q)));
        }

        List<AchievementDto> unlocked = medal != null
                ? achievementService.checkAndUnlock(user) : List.of();

        // a broken bottle can drop a random item (the chance depends on the medal and is set in the database)
        ItemDropDto drop = medal == null ? null
                : itemService.rollDrop(user, DropSource.valueOf("BOTTLE_" + medal.name())).map(ItemDropDto::of).orElse(null);

        return new QuizResultDto(correct, QUESTIONS_PER_QUIZ,
                medal == null ? null : medal.name(), medal == null ? null : medal.getLabel(),
                xp, medal != null, review, unlocked, drop);
    }

    // ---------- Helpers ----------

    private UserBook ownedFinished(AppUser user, Long id) {
        UserBook ub = userBookRepository.findOwned(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Book not found on your shelf"));
        if (!ub.isFinished()) {
            throw new IllegalStateException("Finish the book first, then break the bottle with the quiz");
        }
        return ub;
    }

    private void ensureCanTake(AppUser user, UserBook ub) {
        if (ub.getMedal() != null) {
            throw new IllegalStateException("You already earned the " + ub.getMedal().getLabel().toLowerCase()
                    + " medal for this book");
        }
        attemptRepository.findFirstByUserAndUserBookOrderByCreatedAtDesc(user, ub).ifPresent(last -> {
            long minutes = Duration.between(last.getCreatedAt(), LocalDateTime.now()).toMinutes();
            if (minutes < RETRY_COOLDOWN_MINUTES) {
                long wait = RETRY_COOLDOWN_MINUTES - minutes;
                throw new IllegalStateException("Take a short break. You can try again in "
                        + wait + (wait == 1 ? " minute." : " minutes."));
            }
        });
    }

    /** Options with their original index as id, shuffled for the quiz. */
    private QuestionDto toDto(QuizQuestion q) {
        List<OptionDto> options = new ArrayList<>(optionsInOrder(q));
        Collections.shuffle(options);
        return new QuestionDto(q.getId(), q.getText(), options);
    }

    private List<OptionDto> optionsInOrder(QuizQuestion q) {
        List<OptionDto> list = new ArrayList<>();
        for (int i = 0; i < q.getOptions().size(); i++) {
            list.add(new OptionDto(i, q.getOptions().get(i)));
        }
        return list;
    }
}
