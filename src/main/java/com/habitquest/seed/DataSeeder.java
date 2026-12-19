package com.habitquest.seed;

import com.habitquest.model.*;
import com.habitquest.repository.AchievementRepository;
import com.habitquest.repository.BookRepository;
import com.habitquest.repository.DropRuleRepository;
import com.habitquest.repository.QuizQuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.habitquest.model.AchievementType.*;

/**
 * Fills an empty database with the achievements and a few catalog books that already have quiz questions.
 * It only adds what is missing, so it is safe to run on every start.
 * More questions can be added through the admin endpoint (POST /api/admin/books/{id}/questions).
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final AchievementRepository achievementRepository;
    private final BookRepository bookRepository;
    private final QuizQuestionRepository questionRepository;
    private final DropRuleRepository dropRuleRepository;

    @Override
    @Transactional
    public void run(String... args) {
        seedAchievements();
        seedBooks();
        seedDropRules();
    }

    // ---------- Item drop chances (an admin can change them: PUT /api/admin/drops/{source}) ----------

    private void seedDropRules() {
        int[][] chances = {{50}, {35}, {20}, {40}};
        DropSource[] sources = {DropSource.BOTTLE_GOLD, DropSource.BOTTLE_SILVER, DropSource.BOTTLE_BRONZE, DropSource.DUEL_WIN};
        for (int i = 0; i < sources.length; i++) {
            if (dropRuleRepository.findBySource(sources[i]).isEmpty()) {
                dropRuleRepository.save(new DropRule(sources[i], chances[i][0]));
            }
        }
    }

    // ---------- Achievements ----------

    private void seedAchievements() {
        Set<String> existing = new HashSet<>();
        achievementRepository.findAll().forEach(a -> existing.add(a.getCode()));

        List<Achievement> all = List.of(
                new Achievement("FIRST_STEP", "First Step", "Complete your first habit", "check", HABITS_COMPLETED, 1, 10),
                new Achievement("HABIT_25", "Getting Into It", "Complete 25 habits", "star", HABITS_COMPLETED, 25, 30),
                new Achievement("STEADY_EXPLORER", "Steady Explorer", "100 habits completed", "compass", HABITS_COMPLETED, 100, 100),
                new Achievement("STREAK_3", "Warming Up", "Show up 3 days in a row", "flame", STREAK_DAYS, 3, 15),
                new Achievement("STREAK_7", "One Week Strong", "Show up 7 days in a row", "flame", STREAK_DAYS, 7, 40),
                new Achievement("STREAK_30", "The 30-day Chapter", "Keep reading or building habits for 30 days", "flame", STREAK_DAYS, 30, 150),
                new Achievement("FIRST_CHAPTER", "First Chapter", "Finish your first book", "book", BOOKS_FINISHED, 1, 40),
                new Achievement("BOOKWORM", "Bookworm", "Finish 5 books", "book", BOOKS_FINISHED, 5, 100),
                new Achievement("FIRST_MEDAL", "Proof of Pages", "Earn your first medal with a quiz", "medal", MEDALS_EARNED, 1, 30),
                new Achievement("GOLD_READER", "Golden Reader", "Earn a gold medal", "medal", GOLD_MEDALS, 1, 60),
                new Achievement("MEDAL_COLLECTOR", "Medal Collector", "Earn 5 medals", "medal", MEDALS_EARNED, 5, 120),
                new Achievement("PAGE_TURNER", "Page Turner", "Read for 300 minutes in total", "clock", READING_MINUTES, 300, 50),
                new Achievement("LEVEL_5", "Rising Star", "Reach level 5", "star", LEVEL, 5, 50)
        );
        achievementRepository.saveAll(all.stream().filter(a -> !existing.contains(a.getCode())).toList());
    }

    // ---------- Books with quiz questions ----------

    private void seedBooks() {
        Book atomic = book("Atomic Habits", "James Clear", "Personal growth", 320, "#2E2680");
        addQuestions(atomic, List.of(
                q("What is the central idea of Atomic Habits about improvement?",
                        "Tiny changes, repeated every day, add up to remarkable results",
                        "Big dramatic goals are the only way to change",
                        "Motivation is all you need to change a habit",
                        "Talent decides who builds good habits"),
                q("Which of these is NOT one of the Four Laws of Behavior Change?",
                        "Make it expensive",
                        "Make it obvious",
                        "Make it attractive",
                        "Make it satisfying"),
                q("What are the four stages of a habit loop in the book?",
                        "Cue, craving, response, reward",
                        "Trigger, plan, action, review",
                        "Goal, system, streak, prize",
                        "Start, middle, end, repeat"),
                q("What does the Two-Minute Rule say?",
                        "A new habit should take less than two minutes to start",
                        "You should work on a habit for two minutes before resting",
                        "A habit forms after exactly two minutes of practice",
                        "You have two minutes to decide whether to quit"),
                q("What is habit stacking?",
                        "Linking a new habit to one you already do",
                        "Doing many new habits at the same time",
                        "Keeping a pile of books for your habits",
                        "Rewarding yourself after every habit"),
                q("According to the book, what is each action you take?",
                        "A vote for the type of person you want to become",
                        "A step on a fixed path decided by genes",
                        "A small cost that should be avoided",
                        "A test of your willpower"),
                q("What matters more than goals, according to the book?",
                        "Systems",
                        "Luck",
                        "Intensity",
                        "Deadlines")));

        Book deep = book("Deep Work", "Cal Newport", "Productivity", 304, "#6B66A3");
        addQuestions(deep, List.of(
                q("How does Cal Newport define deep work?",
                        "Focused work without distraction that pushes your cognitive limits",
                        "Work that takes the most hours in a day",
                        "Work done only at night",
                        "Any work done together with a team"),
                q("Which of these is an example of shallow work?",
                        "Answering routine emails",
                        "Writing a research paper in silence",
                        "Learning a hard new skill",
                        "Designing a new system from scratch"),
                q("Which of these is NOT one of the deep work scheduling philosophies?",
                        "Nocturnal",
                        "Monastic",
                        "Bimodal",
                        "Rhythmic"),
                q("What does \"attention residue\" describe?",
                        "Part of your attention stays on the previous task after you switch",
                        "The energy that is left at the end of a work day",
                        "The notes you keep from a meeting",
                        "The habit of checking the phone every hour"),
                q("Which practice does the book suggest to train concentration?",
                        "Productive meditation, such as thinking about one problem on a walk",
                        "Keeping many browser tabs open",
                        "Answering messages as fast as possible",
                        "Working only in short five-minute bursts"),
                q("Which of these is one of the four rules of Deep Work?",
                        "Drain the shallows",
                        "Reply to everything",
                        "Multitask on purpose",
                        "Fill the calendar"),
                q("Which two abilities does Newport say are valuable in the new economy?",
                        "Quickly mastering hard things and producing at an elite level",
                        "Typing fast and attending many meetings",
                        "Being always online and always available",
                        "Managing large teams and long email threads")));

        Book midnight = book("The Midnight Library", "Matt Haig", "Fiction", 288, "#343F6B");
        addQuestions(midnight, List.of(
                q("What is the name of the main character?",
                        "Nora Seed",
                        "Nora Page",
                        "Mina Elm",
                        "Nina Shelf"),
                q("Who is the librarian Nora meets in the Midnight Library?",
                        "Mrs Elm",
                        "Mrs Oak",
                        "Mr Pine",
                        "Miss Birch"),
                q("What does each book in the Midnight Library show?",
                        "A different life Nora could have lived",
                        "A story written by a famous author",
                        "A map of the town where she was born",
                        "A list of her favourite songs"),
                q("What is the name of Nora's cat?",
                        "Voltaire",
                        "Socrates",
                        "Whiskers",
                        "Shakespeare"),
                q("What is the first book Mrs Elm gives Nora?",
                        "The Book of Regrets",
                        "The Book of Dreams",
                        "The Book of Secrets",
                        "The Book of Rules"),
                q("Which of these lives does Nora try?",
                        "A glaciologist working in the Arctic",
                        "An astronaut on the Moon",
                        "A pirate captain at sea",
                        "A chef in a Paris restaurant"),
                q("What lesson does Nora take from her many lives?",
                        "Even an imperfect life holds meaning worth choosing",
                        "A perfect life exists if you pick the right one",
                        "Regrets are the only thing that matters",
                        "Success is the only way to be happy")));

        Book creative = book("The Creative Act", "Rick Rubin", "Creativity", 400, "#5A6B64");
        addQuestions(creative, List.of(
                q("What is Rick Rubin best known for?",
                        "Being a music producer",
                        "Being an architect",
                        "Being a film director",
                        "Being a chess champion"),
                q("Which record label did Rick Rubin co-found?",
                        "Def Jam Recordings",
                        "Motown Records",
                        "Sun Records",
                        "Blue Note Records"),
                q("How does the book see creativity?",
                        "As a fundamental part of being human, not a rare talent",
                        "As a gift for a small group of artists",
                        "As something only done in a studio",
                        "As a skill that only children have"),
                q("What does Rubin suggest as a source of inspiration?",
                        "Paying close attention to nature and the world around you",
                        "Copying the most popular work",
                        "Following the latest trends online",
                        "Asking a large group for ideas"),
                q("What does the book compare early creative ideas to?",
                        "Seeds that need care to grow",
                        "Bricks in a wall",
                        "Coins in a bank",
                        "Stones in a river"),
                q("Who helped Rick Rubin write the book?",
                        "Neil Strauss",
                        "Malcolm Gladwell",
                        "Stephen King",
                        "Tim Ferriss")));
    }

    private Book book(String title, String author, String genre, int pages, String color) {
        return bookRepository.findFirstByTitleIgnoreCaseAndAuthorIgnoreCase(title, author).orElseGet(() -> {
            Book b = new Book();
            b.setTitle(title);
            b.setAuthor(author);
            b.setGenre(genre);
            b.setTotalPages(pages);
            b.setCoverColor(color);
            return bookRepository.save(b);
        });
    }

    /** A question: the right answer first, then three wrong ones. The order is shuffled when a quiz is served. */
    private QuizQuestion q(String text, String right, String wrong1, String wrong2, String wrong3) {
        QuizQuestion q = new QuizQuestion();
        q.setText(text);
        q.setOptions(new java.util.ArrayList<>(List.of(right, wrong1, wrong2, wrong3)));
        q.setCorrectIndex(0);
        return q;
    }

    private void addQuestions(Book book, List<QuizQuestion> questions) {
        if (questionRepository.countByBookId(book.getId()) > 0) return;
        questions.forEach(q -> q.setBook(book));
        questionRepository.saveAll(questions);
    }
}
