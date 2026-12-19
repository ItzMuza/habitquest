package com.habitquest.service;

import com.habitquest.api.dto.AchievementDto;
import com.habitquest.dto.BookForm;
import com.habitquest.dto.LibraryView;
import com.habitquest.dto.ReadingSummary;
import com.habitquest.model.*;
import com.habitquest.repository.BookRepository;
import com.habitquest.repository.ReadingLogRepository;
import com.habitquest.repository.UserBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LibraryService {

    public static final int DAILY_GOAL_MINUTES = 30;
    public static final int DAILY_BOTTLE_XP = 30;
    public static final int BOOK_FINISHED_XP = 120;
    public static final int YEARLY_GOAL = 12;
    private static final int PAGE_SIZE = 6;
    private static final String[] COVER_COLORS =
            {"#2E2680", "#5A6B64", "#6B66A3", "#343F6B", "#7A4B5B", "#3F6B7A"};

    private final BookRepository bookRepository;
    private final UserBookRepository userBookRepository;
    private final ReadingLogRepository readingLogRepository;
    private final UserService userService;
    private final AchievementService achievementService;

    /** Result of saving a reading session: a message and the achievements it unlocked. */
    public record LogResult(String message, List<AchievementDto> unlocked) {}

    // ---------- Shelf ----------

    @Transactional(readOnly = true)
    public UserBook getOwned(AppUser user, Long id) {
        return userBookRepository.findOwned(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Book not found on your shelf"));
    }

    /** Adds a book to the user's shelf. Returns false if it is already there. */
    @Transactional
    public boolean addBook(AppUser user, BookForm form) {
        String title = form.getTitle().trim();
        String author = form.getAuthor().trim();

        Book book = bookRepository.findFirstByTitleIgnoreCaseAndAuthorIgnoreCase(title, author)
                .orElseGet(() -> {
                    Book b = new Book();
                    b.setTitle(title);
                    b.setAuthor(author);
                    b.setGenre(form.getGenre() == null || form.getGenre().isBlank() ? null : form.getGenre().trim());
                    b.setTotalPages(form.getTotalPages());
                    b.setCoverColor(COVER_COLORS[Math.floorMod(title.toLowerCase().hashCode(), COVER_COLORS.length)]);
                    return bookRepository.save(b);
                });

        if (userBookRepository.existsByUserAndBook(user, book)) {
            return false;
        }

        UserBook ub = new UserBook();
        ub.setUser(user);
        ub.setBook(book);
        ReadingStatus status = ReadingStatus.valueOf(form.getStatus());
        ub.setStatus(status);
        LocalDate today = LocalDate.now();
        if (status == ReadingStatus.READING) {
            ub.setStartedAt(today);
        } else if (status == ReadingStatus.FINISHED) {
            // Added as already finished: no XP, to stop users farming rewards
            ub.setStartedAt(today);
            ub.setFinishedAt(today);
            ub.setCurrentPage(book.getTotalPages());
        }
        userBookRepository.save(ub);
        return true;
    }

    @Transactional
    public void startReading(AppUser user, Long id) {
        UserBook ub = getOwned(user, id);
        if (ub.isWanted()) {
            ub.setStatus(ReadingStatus.READING);
            ub.setStartedAt(LocalDate.now());
            userBookRepository.save(ub);
        }
    }

    @Transactional
    public void remove(AppUser user, Long id) {
        userBookRepository.delete(getOwned(user, id));
    }

    // ---------- Logging reading ----------

    /** Saves a reading session and returns a short message for the user. */
    @Transactional
    public LogResult logReading(AppUser user, Long userBookId, int minutes, int newPage) {
        UserBook ub = getOwned(user, userBookId);
        if (ub.isFinished()) {
            throw new IllegalStateException("This book is already finished");
        }
        LocalDate today = LocalDate.now();
        int total = ub.getBook().getTotalPages();
        newPage = Math.max(0, Math.min(newPage, total));

        long before = readingLogRepository.sumMinutes(user, today);

        ReadingLog log = new ReadingLog();
        log.setUser(user);
        log.setUserBook(ub);
        log.setLogDate(today);
        log.setMinutes(minutes);
        log.setPagesRead(Math.max(0, newPage - ub.getCurrentPage()));
        readingLogRepository.save(log);

        if (ub.isWanted()) {
            ub.setStatus(ReadingStatus.READING);
            ub.setStartedAt(today);
        }
        ub.setCurrentPage(newPage);

        int xp = 0;
        StringBuilder msg = new StringBuilder("Reading logged!");

        if (before < DAILY_GOAL_MINUTES && before + minutes >= DAILY_GOAL_MINUTES) {
            xp += DAILY_BOTTLE_XP;
            msg.append(" Your daily bottle is full.");
        }
        if (newPage >= total) {
            ub.setStatus(ReadingStatus.FINISHED);
            ub.setFinishedAt(today);
            ub.setXpAwarded(BOOK_FINISHED_XP);
            xp += BOOK_FINISHED_XP;
            msg.append(" You finished \"").append(ub.getBook().getTitle()).append("\"! Take the quiz to earn a medal.");
        }
        userBookRepository.save(ub);

        if (xp > 0) {
            userService.addXp(user.getId(), xp);
            msg.append(" +").append(xp).append(" XP");
        }
        return new LogResult(msg.toString(), achievementService.checkAndUnlock(user));
    }

    // ---------- Views ----------

    @Transactional(readOnly = true)
    public ReadingSummary summary(AppUser user) {
        return buildSummary(user, userBookRepository.findAllWithBook(user));
    }

    private ReadingSummary buildSummary(AppUser user, List<UserBook> all) {
        int minutes = (int) readingLogRepository.sumMinutes(user, LocalDate.now());
        Optional<UserBook> current = all.stream()
                .filter(UserBook::isReading)
                .max(Comparator.comparing(ub -> ub.getStartedAt() == null ? LocalDate.MIN : ub.getStartedAt()));
        return ReadingSummary.builder()
                .currentBook(current.orElse(null))
                .minutesToday(minutes)
                .goal(DAILY_GOAL_MINUTES)
                .bottlePercent(Math.min(100, minutes * 100 / DAILY_GOAL_MINUTES))
                .minutesLeft(Math.max(0, DAILY_GOAL_MINUTES - minutes))
                .build();
    }

    @Transactional(readOnly = true)
    public LibraryView view(AppUser user, String status, String query, int page) {
        List<UserBook> all = userBookRepository.findAllWithBook(user);

        List<UserBook> filtered = all.stream()
                .filter(ub -> switch (status) {
                    case "reading" -> ub.isReading();
                    case "want" -> ub.isWanted();
                    case "finished" -> ub.isFinished();
                    default -> true;
                })
                .filter(ub -> query == null || query.isBlank()
                        || ub.getBook().getTitle().toLowerCase().contains(query.trim().toLowerCase())
                        || ub.getBook().getAuthor().toLowerCase().contains(query.trim().toLowerCase()))
                .toList();

        int totalItems = filtered.size();
        int totalPages = Math.max(1, (totalItems + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.max(1, Math.min(page, totalPages));
        int fromIdx = (current - 1) * PAGE_SIZE;
        int toIdx = Math.min(totalItems, fromIdx + PAGE_SIZE);

        int year = LocalDate.now().getYear();
        int yearFinished = (int) all.stream()
                .filter(ub -> ub.isFinished() && ub.getFinishedAt() != null && ub.getFinishedAt().getYear() == year)
                .count();

        return LibraryView.builder()
                .summary(buildSummary(user, all))
                .countAll(all.size())
                .countReading((int) all.stream().filter(UserBook::isReading).count())
                .countWanted((int) all.stream().filter(UserBook::isWanted).count())
                .countFinished((int) all.stream().filter(UserBook::isFinished).count())
                .cards(filtered.subList(fromIdx, toIdx))
                .page(current).totalPages(totalPages).totalItems(totalItems)
                .from(totalItems == 0 ? 0 : fromIdx + 1).to(toIdx)
                .year(year).yearFinished(yearFinished).yearGoal(YEARLY_GOAL)
                .yearPercent(Math.min(100, yearFinished * 100 / YEARLY_GOAL))
                .build();
    }
}
