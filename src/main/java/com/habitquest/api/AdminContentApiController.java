package com.habitquest.api;

import com.habitquest.model.*;
import com.habitquest.repository.*;
import com.habitquest.service.ItemService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Admin panel API (admin only, see SecurityConfig): overview, books, achievements, items and users.
 * Quiz questions and drop chances are in AdminApiController; posts are moderated through the feed API,
 * where an admin may delete any post or comment.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminContentApiController {

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final QuizQuestionRepository questionRepository;
    private final UserBookRepository userBookRepository;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final UserItemRepository userItemRepository;
    private final PostRepository postRepository;
    private final DuelRepository duelRepository;
    private final ItemService itemService;

    // ---------- Overview ----------

    public record OverviewDto(long users, long books, long questions, long achievements, long posts, long duels) {}

    @GetMapping("/overview")
    public OverviewDto overview() {
        return new OverviewDto(userRepository.count(), bookRepository.count(), questionRepository.count(),
                achievementRepository.count(), postRepository.count(), duelRepository.count());
    }

    // ---------- Books ----------

    public record BookRow(Long id, String title, String author, String genre, int totalPages,
                          String coverColor, long questions) {
        static BookRow of(Book b, long questions) {
            return new BookRow(b.getId(), b.getTitle(), b.getAuthor(), b.getGenre(), b.getTotalPages(),
                    b.getCoverColor(), questions);
        }
    }

    public record BookAdminForm(
            @NotBlank(message = "Enter the title") @Size(max = 150, message = "Keep the title under 150 characters") String title,
            @NotBlank(message = "Enter the author") @Size(max = 100, message = "Keep the author under 100 characters") String author,
            @Size(max = 50, message = "Keep the genre under 50 characters") String genre,
            @Min(value = 1, message = "A book has at least 1 page") @Max(value = 5000, message = "At most 5000 pages") int totalPages,
            @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "Use a color like #2E2680") String coverColor) {}

    @GetMapping("/books")
    public List<BookRow> books() {
        return bookRepository.findAll().stream()
                .sorted((a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()))
                .map(b -> BookRow.of(b, questionRepository.countByBookId(b.getId())))
                .toList();
    }

    @PostMapping("/books")
    @ResponseStatus(HttpStatus.CREATED)
    public BookRow createBook(@Valid @RequestBody BookAdminForm form) {
        Book b = new Book();
        apply(b, form);
        bookRepository.save(b);
        return BookRow.of(b, 0);
    }

    @PutMapping("/books/{id}")
    public BookRow updateBook(@PathVariable Long id, @Valid @RequestBody BookAdminForm form) {
        Book b = bookRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Book not found"));
        apply(b, form);
        bookRepository.save(b);
        return BookRow.of(b, questionRepository.countByBookId(id));
    }

    /** A book that is on somebody's shelf cannot be deleted: their progress and medals would be lost. */
    @DeleteMapping("/books/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteBook(@PathVariable Long id) {
        Book b = bookRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Book not found"));
        if (userBookRepository.existsByBook(b)) {
            throw new IllegalStateException("Readers have this book on their shelf, so it cannot be deleted");
        }
        questionRepository.deleteByBookId(id);
        bookRepository.delete(b);
    }

    private static void apply(Book b, BookAdminForm f) {
        b.setTitle(f.title().trim());
        b.setAuthor(f.author().trim());
        b.setGenre(f.genre() == null || f.genre().isBlank() ? null : f.genre().trim());
        b.setTotalPages(f.totalPages());
        b.setCoverColor(f.coverColor() == null || f.coverColor().isBlank() ? "#2E2680" : f.coverColor());
    }

    // ---------- Quiz questions of a book (list; add and delete are in AdminApiController) ----------

    public record QuestionRow(Long id, String text, List<String> options, int correctIndex) {}

    @GetMapping("/books/{bookId}/pool")
    public List<QuestionRow> pool(@PathVariable Long bookId) {
        return questionRepository.findByBookId(bookId).stream()
                .map(q -> new QuestionRow(q.getId(), q.getText(), new ArrayList<>(q.getOptions()), q.getCorrectIndex()))
                .toList();
    }

    // ---------- Achievements ----------

    public record AchievementRow(Long id, String code, String title, String description, String icon,
                                 String type, int threshold, int rewardXp) {
        static AchievementRow of(Achievement a) {
            return new AchievementRow(a.getId(), a.getCode(), a.getTitle(), a.getDescription(), a.getIcon(),
                    a.getType().name(), a.getThreshold(), a.getRewardXp());
        }
    }

    public record AchievementAdminForm(
            @NotBlank(message = "Enter a code") @Pattern(regexp = "^[A-Z0-9_]{2,40}$", message = "Use capital letters, digits and _") String code,
            @NotBlank(message = "Enter the title") @Size(max = 60, message = "Keep the title under 60 characters") String title,
            @NotBlank(message = "Enter the description") @Size(max = 120, message = "Keep the description under 120 characters") String description,
            @Size(max = 20, message = "Keep the icon under 20 characters") String icon,
            @NotNull(message = "Choose what it counts") AchievementType type,
            @Min(value = 1, message = "At least 1") int threshold,
            @Min(value = 0, message = "XP cannot be negative") @Max(value = 1000, message = "At most 1000 XP") int rewardXp) {}

    @GetMapping("/achievements")
    public List<AchievementRow> achievements() {
        return achievementRepository.findAllByOrderByIdAsc().stream().map(AchievementRow::of).toList();
    }

    @GetMapping("/achievement-types")
    public List<String> achievementTypes() {
        return java.util.Arrays.stream(AchievementType.values()).map(Enum::name).toList();
    }

    @PostMapping("/achievements")
    @ResponseStatus(HttpStatus.CREATED)
    public AchievementRow createAchievement(@Valid @RequestBody AchievementAdminForm form) {
        if (achievementRepository.existsByCodeIgnoreCase(form.code())) {
            throw new BadRequestException("This code is already used");
        }
        Achievement a = new Achievement();
        apply(a, form);
        return AchievementRow.of(achievementRepository.save(a));
    }

    @PutMapping("/achievements/{id}")
    public AchievementRow updateAchievement(@PathVariable Long id, @Valid @RequestBody AchievementAdminForm form) {
        Achievement a = achievementRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Achievement not found"));
        if (achievementRepository.existsByCodeIgnoreCaseAndIdNot(form.code(), id)) {
            throw new BadRequestException("This code is already used");
        }
        apply(a, form);
        return AchievementRow.of(achievementRepository.save(a));
    }

    @DeleteMapping("/achievements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteAchievement(@PathVariable Long id) {
        Achievement a = achievementRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Achievement not found"));
        userAchievementRepository.deleteByAchievement(a);
        achievementRepository.delete(a);
    }

    private static void apply(Achievement a, AchievementAdminForm f) {
        a.setCode(f.code().trim().toUpperCase());
        a.setTitle(f.title().trim());
        a.setDescription(f.description().trim());
        a.setIcon(f.icon() == null || f.icon().isBlank() ? "star" : f.icon().trim());
        a.setType(f.type());
        a.setThreshold(f.threshold());
        a.setRewardXp(f.rewardXp());
    }

    // ---------- Items ----------

    public record ItemStatRow(String type, String label, long available, long armed, long inBet, long used) {}

    @GetMapping("/items")
    public List<ItemStatRow> items() {
        List<ItemStatRow> rows = new ArrayList<>();
        for (ItemType t : ItemType.values()) {
            rows.add(new ItemStatRow(t.name(), t.getLabel(),
                    userItemRepository.countByTypeAndStatus(t, ItemStatus.AVAILABLE),
                    userItemRepository.countByTypeAndStatus(t, ItemStatus.ARMED),
                    userItemRepository.countByTypeAndStatus(t, ItemStatus.IN_BET),
                    userItemRepository.countByTypeAndStatus(t, ItemStatus.USED)));
        }
        return rows;
    }

    // ---------- Users ----------

    public record UserRow(Long id, String username, String email, String role, int level, int xp) {}

    public record GiftForm(ItemType type) {}

    @GetMapping("/users")
    public List<UserRow> users() {
        return userRepository.findAll().stream()
                .sorted((a, b) -> a.getUsername().compareToIgnoreCase(b.getUsername()))
                .map(u -> new UserRow(u.getId(), u.getUsername(), u.getEmail(), u.getRole().name(),
                        com.habitquest.util.LevelUtil.levelFor(u.getXp()), u.getXp()))
                .toList();
    }

    /** Handy for balancing and for the demo: give a player an Armor or a Sword. */
    @PostMapping("/users/{id}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> gift(@PathVariable Long id, @RequestBody GiftForm form) {
        AppUser u = userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Player not found"));
        if (form == null || form.type() == null) throw new BadRequestException("Choose Armor or Sword");
        UserItem item = itemService.grant(u, form.type(), "Admin gift");
        return Map.of("id", item.getId(), "type", item.getType().name());
    }
}
