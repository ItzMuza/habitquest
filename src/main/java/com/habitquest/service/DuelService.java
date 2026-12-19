package com.habitquest.service;

import com.habitquest.api.BadRequestException;
import com.habitquest.api.dto.DuelDtos.*;
import com.habitquest.api.dto.ItemDtos.ItemDto;
import com.habitquest.api.dto.QuizDtos.OptionDto;
import com.habitquest.api.dto.QuizDtos.QuestionDto;
import com.habitquest.model.*;
import com.habitquest.repository.*;
import com.habitquest.util.DuelRules;
import com.habitquest.util.LevelUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * The Duel Arena (asynchronous MVP).
 *
 * Flow: the challenger picks an opponent, a deck of up to 3 medal books and a bet (XP and/or items, locked at once).
 * The opponent accepts with an equal bet and their own deck, and chooses which book of the challenger's deck the
 * challenger must answer about. The challenger then chooses a book from the opponent's deck. After that each player
 * answers 5 random questions (20 seconds each) within 24 hours. More correct answers wins, a tie is decided by time.
 * The winner takes both bets and may get a random item. If nobody plays (declined or 24 hours passed) all bets are returned.
 */
@Service
@RequiredArgsConstructor
public class DuelService {

    public static final int QUESTIONS = 5;
    public static final int SECONDS_PER_QUESTION = 20;
    public static final int DEADLINE_HOURS = 24;
    public static final int MAX_DECK = 3;
    public static final int MAX_BET_ITEMS = 2;
    public static final int MAX_LEVEL_GAP = 3;
    /** Extra time allowed on top of 5 x 20 seconds for the network and page loads. */
    private static final long GRACE_MILLIS = 30_000;

    private final DuelRepository duelRepository;
    private final DuelRoundRepository roundRepository;
    private final UserRepository userRepository;
    private final UserBookRepository userBookRepository;
    private final QuizQuestionRepository questionRepository;
    private final UserItemRepository itemRepository;
    private final UserService userService;
    private final ItemService itemService;

    // ---------- Lists ----------

    @Transactional
    public DuelsDto overview(AppUser viewer) {
        AppUser me = reload(viewer);
        List<Duel> duels = duelRepository.findAllFor(me);
        duels.forEach(this::expireIfNeeded);

        int played = 0, won = 0;
        List<DuelDto> active = new ArrayList<>();
        List<DuelDto> past = new ArrayList<>();
        for (Duel d : duels) {
            if (d.getStatus() == DuelStatus.FINISHED || d.getStatus() == DuelStatus.DRAW) played++;
            if (d.getStatus() == DuelStatus.FINISHED && d.getWinner() != null && d.getWinner().getId().equals(me.getId())) won++;
            if (d.getStatus().isOpen()) active.add(toDto(me, d));
            else if (past.size() < 20) past.add(toDto(me, d));
        }
        return new DuelsDto(won, played, active, past);
    }

    /** Players whose level is close to mine. */
    @Transactional(readOnly = true)
    public List<PlayerDto> rivals(AppUser viewer) {
        AppUser me = reload(viewer);
        int myLevel = LevelUtil.levelFor(me.getXp());
        return userRepository.findAll().stream()
                .filter(u -> !u.getId().equals(me.getId()))
                .filter(u -> DuelRules.levelsClose(myLevel, LevelUtil.levelFor(u.getXp()), MAX_LEVEL_GAP))
                .sorted(Comparator.comparingInt((AppUser u) -> Math.abs(LevelUtil.levelFor(u.getXp()) - myLevel))
                        .thenComparing(AppUser::getUsername))
                .limit(12)
                .map(this::player)
                .toList();
    }

    /** Books that can enter my deck, my available items and my XP limit for bets. */
    @Transactional(readOnly = true)
    public DuelOptionsDto options(AppUser viewer) {
        AppUser me = reload(viewer);
        List<DeckBookDto> books = userBookRepository.findWithMedal(me).stream()
                .filter(ub -> questionRepository.countByBookId(ub.getBook().getId()) >= QUESTIONS)
                .map(this::deckBook)
                .toList();
        List<ItemDto> items = itemService.inventory(me).stream()
                .filter(i -> i.getStatus() == ItemStatus.AVAILABLE)
                .map(ItemDto::of)
                .toList();
        return new DuelOptionsDto(me.getXp(), DuelRules.maxXpBet(me.getXp()), MAX_DECK, MAX_BET_ITEMS, books, items);
    }

    @Transactional
    public DuelDto get(AppUser viewer, Long id) {
        AppUser me = reload(viewer);
        return toDto(me, owned(me, id));
    }

    // ---------- Challenge ----------

    @Transactional
    public DuelDto challenge(AppUser viewer, ChallengeRequest req) {
        AppUser me = reload(viewer);
        if (req == null || req.opponentId() == null) throw new BadRequestException("Choose a rival");
        AppUser opponent = userRepository.findById(req.opponentId())
                .orElseThrow(() -> new IllegalArgumentException("Rival not found"));
        if (opponent.getId().equals(me.getId())) throw new BadRequestException("You cannot duel yourself");
        if (!DuelRules.levelsClose(LevelUtil.levelFor(me.getXp()), LevelUtil.levelFor(opponent.getXp()), MAX_LEVEL_GAP)) {
            throw new BadRequestException("Your levels are too far apart. Pick a rival within " + MAX_LEVEL_GAP + " levels.");
        }
        boolean alreadyDueling = duelRepository.findAllFor(me).stream()
                .filter(d -> d.getStatus().isOpen())
                .anyMatch(d -> d.getChallenger().getId().equals(opponent.getId()) || d.getOpponent().getId().equals(opponent.getId()));
        if (alreadyDueling) throw new BadRequestException("You already have an open duel with " + opponent.getUsername());

        List<UserBook> deck = validDeck(me, req.deckBookIds());
        int betXp = req.betXp();
        if (betXp < 0 || betXp > DuelRules.maxXpBet(me.getXp())) {
            throw new BadRequestException("You can stake at most " + DuelRules.maxXpBet(me.getXp()) + " XP (20% of your XP)");
        }
        List<UserItem> items = validBetItems(me, req.betItemIds());

        Duel duel = new Duel();
        duel.setChallenger(me);
        duel.setOpponent(opponent);
        duel.setChallengerDeck(new ArrayList<>(deck.stream().map(UserBook::getId).toList()));
        duel.setChallengerXp(betXp);
        duel.setChallengerItems(itemTypes(items));
        duel.setDeadline(LocalDateTime.now().plusHours(DEADLINE_HOURS));
        duelRepository.save(duel);

        lockBet(me, betXp, items, duel);
        return toDto(me, duel);
    }

    // ---------- Opponent answers ----------

    @Transactional
    public DuelDto respond(AppUser viewer, Long id, RespondRequest req) {
        AppUser me = reload(viewer);
        Duel d = owned(me, id);
        if (!d.getOpponent().getId().equals(me.getId())) throw new BadRequestException("Only the invited player can answer");
        if (d.getStatus() != DuelStatus.INVITED) throw new IllegalStateException("This challenge was already answered");

        if (req == null || !req.accept()) {
            refund(d);
            d.setStatus(DuelStatus.DECLINED);
            d.setFinishedAt(LocalDateTime.now());
            return toDto(me, duelRepository.save(d));
        }

        List<UserBook> deck = validDeck(me, req.deckBookIds());
        if (req.pickBookId() == null || !d.getChallengerDeck().contains(req.pickBookId())) {
            throw new BadRequestException("Choose one book from the challenger's deck");
        }
        // an equal bet: the same XP and the same number of items
        int betXp = d.getChallengerXp();
        if (betXp > DuelRules.maxXpBet(me.getXp())) {
            throw new BadRequestException("You cannot match the " + betXp + " XP bet (the limit for you is "
                    + DuelRules.maxXpBet(me.getXp()) + " XP). You can decline.");
        }
        int itemCount = itemRepository.findByDuel(d).size();
        List<UserItem> items = validBetItems(me, req.betItemIds());
        if (items.size() != itemCount) {
            throw new BadRequestException("Match the bet: stake " + itemCount + (itemCount == 1 ? " item" : " items"));
        }

        d.setOpponentDeck(new ArrayList<>(deck.stream().map(UserBook::getId).toList()));
        d.setOpponentXp(betXp);
        d.setOpponentItems(itemTypes(items));
        d.setBookForChallenger(req.pickBookId());
        d.setStatus(DuelStatus.PICKING);
        d.setDeadline(LocalDateTime.now().plusHours(DEADLINE_HOURS));
        duelRepository.save(d);

        lockBet(me, betXp, items, d);
        return toDto(me, d);
    }

    /** The challenger chooses which book of the opponent's deck the opponent must answer about. */
    @Transactional
    public DuelDto pick(AppUser viewer, Long id, Long bookId) {
        AppUser me = reload(viewer);
        Duel d = owned(me, id);
        if (!d.getChallenger().getId().equals(me.getId())) throw new BadRequestException("Only the challenger chooses this book");
        if (d.getStatus() != DuelStatus.PICKING) throw new IllegalStateException("There is nothing to choose right now");
        if (bookId == null || !d.getOpponentDeck().contains(bookId)) {
            throw new BadRequestException("Choose one book from your rival's deck");
        }
        d.setBookForOpponent(bookId);
        d.setStatus(DuelStatus.ACTIVE);
        d.setDeadline(LocalDateTime.now().plusHours(DEADLINE_HOURS));
        return toDto(me, duelRepository.save(d));
    }

    // ---------- Playing ----------

    /** Starts (or resumes) my quiz. The questions are stored, so a reload gives the same questions. */
    @Transactional
    public DuelQuizDto start(AppUser viewer, Long id) {
        AppUser me = reload(viewer);
        Duel d = owned(me, id);
        if (d.getStatus() != DuelStatus.ACTIVE) throw new IllegalStateException("This duel is not live right now");

        DuelRound round = roundRepository.findByDuelAndPlayer(d, me).orElse(null);
        if (round != null && round.isSubmitted()) throw new IllegalStateException("You already played this duel");

        UserBook ub = userBookRepository.findById(myBookId(d, me))
                .orElseThrow(() -> new IllegalStateException("The duel book is missing"));
        Book book = ub.getBook();

        if (round == null) {
            List<QuizQuestion> pool = new ArrayList<>(questionRepository.findByBookId(book.getId()));
            if (pool.size() < QUESTIONS) throw new IllegalStateException("This book has too few questions");
            Collections.shuffle(pool);
            round = new DuelRound();
            round.setDuel(d);
            round.setPlayer(me);
            round.setQuestionIds(new ArrayList<>(pool.subList(0, QUESTIONS).stream().map(QuizQuestion::getId).toList()));
            round.setStartedAt(LocalDateTime.now());
            roundRepository.save(round);
        }

        Map<Long, QuizQuestion> byId = questionRepository.findAllById(round.getQuestionIds()).stream()
                .collect(Collectors.toMap(QuizQuestion::getId, q -> q));
        List<QuestionDto> questions = new ArrayList<>();
        for (Long qid : round.getQuestionIds()) {
            QuizQuestion q = byId.get(qid);
            if (q != null) questions.add(questionDto(q));
        }
        return new DuelQuizDto(d.getId(), book.getTitle(), book.getAuthor(), book.getCoverColor(),
                SECONDS_PER_QUESTION, questions);
    }

    @Transactional
    public DuelPlayResultDto submit(AppUser viewer, Long id, List<DuelAnswerDto> answers) {
        AppUser me = reload(viewer);
        Duel d = owned(me, id);
        if (d.getStatus() != DuelStatus.ACTIVE) throw new IllegalStateException("This duel is not live right now");
        DuelRound round = roundRepository.findByDuelAndPlayer(d, me)
                .orElseThrow(() -> new IllegalStateException("Start the duel first"));
        if (round.isSubmitted()) throw new IllegalStateException("You already played this duel");
        if (answers == null || answers.size() != QUESTIONS) throw new BadRequestException("Answer all " + QUESTIONS + " questions");

        Map<Long, QuizQuestion> byId = questionRepository.findAllById(round.getQuestionIds()).stream()
                .collect(Collectors.toMap(QuizQuestion::getId, q -> q));
        long limit = SECONDS_PER_QUESTION * 1000L;
        long elapsed = Duration.between(round.getStartedAt(), LocalDateTime.now()).toMillis();
        boolean tooSlow = elapsed > QUESTIONS * limit + GRACE_MILLIS; // the page was left open: counts as no answers

        Set<Long> seen = new HashSet<>();
        int correct = 0;
        long totalMillis = 0;
        for (DuelAnswerDto a : answers) {
            QuizQuestion q = a == null || a.questionId() == null ? null : byId.get(a.questionId());
            if (q == null || !seen.add(q.getId())) throw new BadRequestException("These answers do not belong to this duel");
            Integer picked = a.optionId();
            if (picked != null && (picked < 0 || picked >= q.getOptions().size())) throw new BadRequestException("Unknown answer option");

            long millis = a.millis() == null ? limit : Math.max(0, Math.min(a.millis(), limit));
            boolean inTime = a.millis() != null && a.millis() <= limit + 1000;
            totalMillis += picked == null ? limit : millis;
            if (!tooSlow && inTime && picked != null && picked == q.getCorrectIndex()) correct++;
        }

        round.setCorrectCount(correct);
        round.setTotalMillis(totalMillis);
        round.setSubmittedAt(LocalDateTime.now());
        roundRepository.save(round);

        if (roundRepository.findByDuel(d).stream().filter(DuelRound::isSubmitted).count() == 2) {
            finish(d);
        }
        return new DuelPlayResultDto(correct, QUESTIONS, totalMillis, toDto(me, duelRepository.save(d)));
    }

    // ---------- Result, refunds, expiry ----------

    /** Both players finished: decide the winner, move the bets, maybe drop an item. */
    private void finish(Duel d) {
        DuelRound rc = null, ro = null;
        for (DuelRound r : roundRepository.findByDuel(d)) {
            if (r.getPlayer().getId().equals(d.getChallenger().getId())) rc = r;
            else ro = r;
        }
        d.setFinishedAt(LocalDateTime.now());
        int result = DuelRules.decide(rc.getCorrectCount(), rc.getTotalMillis(), ro.getCorrectCount(), ro.getTotalMillis());
        if (result == 0) {
            refund(d);
            d.setStatus(DuelStatus.DRAW);
            return;
        }
        AppUser winner = result > 0 ? d.getChallenger() : d.getOpponent();
        userService.addXp(winner.getId(), d.getChallengerXp() + d.getOpponentXp());
        List<UserItem> staked = itemRepository.findByDuel(d);
        for (UserItem item : staked) {
            item.setUser(winner);
            item.setStatus(ItemStatus.AVAILABLE);
            item.setDuel(null);
        }
        itemRepository.saveAll(staked);
        d.setWinner(winner);
        d.setStatus(DuelStatus.FINISHED);
        itemService.rollDrop(winner, DropSource.DUEL_WIN).ifPresent(i -> d.setDroppedItem(i.getType().name()));
    }

    /** Nobody won: every player gets their XP and items back. */
    private void refund(Duel d) {
        if (d.getChallengerXp() > 0) userService.addXp(d.getChallenger().getId(), d.getChallengerXp());
        if (d.getOpponentXp() > 0) userService.addXp(d.getOpponent().getId(), d.getOpponentXp());
        List<UserItem> staked = itemRepository.findByDuel(d);
        for (UserItem item : staked) {
            item.setStatus(ItemStatus.AVAILABLE);
            item.setDuel(null);
        }
        itemRepository.saveAll(staked);
    }

    /** No answer in 24 hours: the duel is cancelled and the bets go back. */
    private void expireIfNeeded(Duel d) {
        if (d.getStatus().isOpen() && LocalDateTime.now().isAfter(d.getDeadline())) {
            refund(d);
            d.setStatus(DuelStatus.CANCELLED);
            d.setFinishedAt(LocalDateTime.now());
            duelRepository.save(d);
        }
    }

    // ---------- Helpers ----------

    private AppUser reload(AppUser u) {
        return userRepository.findById(u.getId()).orElseThrow();
    }

    private Duel owned(AppUser me, Long id) {
        Duel d = duelRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Duel not found"));
        boolean mine = d.getChallenger().getId().equals(me.getId()) || d.getOpponent().getId().equals(me.getId());
        if (!mine) throw new IllegalArgumentException("Duel not found");
        expireIfNeeded(d);
        return d;
    }

    private Long myBookId(Duel d, AppUser me) {
        Long id = d.getChallenger().getId().equals(me.getId()) ? d.getBookForChallenger() : d.getBookForOpponent();
        if (id == null) throw new IllegalStateException("The duel book is not chosen yet");
        return id;
    }

    /** 1 to 3 of my own books, each with a medal and enough quiz questions. */
    private List<UserBook> validDeck(AppUser me, List<Long> ids) {
        List<Long> unique = ids == null ? List.of() : ids.stream().filter(Objects::nonNull).distinct().toList();
        if (unique.isEmpty() || unique.size() > MAX_DECK) {
            throw new BadRequestException("Pick 1 to " + MAX_DECK + " finished books with a medal");
        }
        List<UserBook> deck = new ArrayList<>();
        for (Long id : unique) {
            UserBook ub = userBookRepository.findOwned(id, me)
                    .orElseThrow(() -> new BadRequestException("One of the books is not on your shelf"));
            String title = ub.getBook().getTitle();
            if (ub.getMedal() == null) throw new BadRequestException("\"" + title + "\" has no medal yet");
            if (questionRepository.countByBookId(ub.getBook().getId()) < QUESTIONS) {
                throw new BadRequestException("\"" + title + "\" does not have enough questions for a duel");
            }
            deck.add(ub);
        }
        return deck;
    }

    /** Up to 2 of my items that are available. */
    private List<UserItem> validBetItems(AppUser me, List<Long> ids) {
        List<Long> unique = ids == null ? List.of() : ids.stream().filter(Objects::nonNull).distinct().toList();
        if (unique.size() > MAX_BET_ITEMS) throw new BadRequestException("You can stake at most " + MAX_BET_ITEMS + " items");
        if (unique.isEmpty()) return List.of();
        List<UserItem> items = itemRepository.findByIdInAndUser(unique, me);
        if (items.size() != unique.size() || items.stream().anyMatch(i -> i.getStatus() != ItemStatus.AVAILABLE)) {
            throw new BadRequestException("Choose items that are available in your inventory");
        }
        return items;
    }

    /** Takes the XP from the player and marks the items IN_BET. */
    private void lockBet(AppUser player, int xp, List<UserItem> items, Duel duel) {
        if (xp > 0) userService.addXp(player.getId(), -xp);
        for (UserItem item : items) {
            item.setStatus(ItemStatus.IN_BET);
            item.setDuel(duel);
        }
        itemRepository.saveAll(items);
    }

    private String itemTypes(List<UserItem> items) {
        return items.stream().map(i -> i.getType().name()).collect(Collectors.joining(","));
    }

    private List<String> splitTypes(String csv) {
        return csv == null || csv.isBlank() ? List.of() : Arrays.asList(csv.split(","));
    }

    private QuestionDto questionDto(QuizQuestion q) {
        List<OptionDto> options = new ArrayList<>();
        for (int i = 0; i < q.getOptions().size(); i++) options.add(new OptionDto(i, q.getOptions().get(i)));
        Collections.shuffle(options);
        return new QuestionDto(q.getId(), q.getText(), options);
    }

    private PlayerDto player(AppUser u) {
        int level = LevelUtil.levelFor(u.getXp());
        return new PlayerDto(u.getId(), u.getUsername(), u.getInitials(), level, LevelUtil.titleFor(level));
    }

    private DeckBookDto deckBook(UserBook ub) {
        Book b = ub.getBook();
        return new DeckBookDto(ub.getId(), b.getTitle(), b.getAuthor(), b.getCoverColor(),
                ub.getMedal() == null ? null : ub.getMedal().name());
    }

    /** The duel as one player sees it. */
    private DuelDto toDto(AppUser me, Duel d) {
        boolean iAmChallenger = d.getChallenger().getId().equals(me.getId());
        List<DuelRound> rounds = roundRepository.findByDuel(d);
        DuelRound mine = rounds.stream().filter(r -> r.getPlayer().getId().equals(me.getId())).findFirst().orElse(null);
        DuelRound theirs = rounds.stream().filter(r -> !r.getPlayer().getId().equals(me.getId())).findFirst().orElse(null);
        boolean iPlayed = mine != null && mine.isSubmitted();
        boolean theyPlayed = theirs != null && theirs.isSubmitted();
        boolean over = d.getStatus() == DuelStatus.FINISHED || d.getStatus() == DuelStatus.DRAW;

        List<Long> allIds = new ArrayList<>(d.getChallengerDeck());
        allIds.addAll(d.getOpponentDeck());
        Map<Long, UserBook> books = userBookRepository.findAllById(allIds).stream()
                .collect(Collectors.toMap(UserBook::getId, b -> b));
        List<DeckBookDto> challengerDeck = d.getChallengerDeck().stream().map(books::get).filter(Objects::nonNull).map(this::deckBook).toList();
        List<DeckBookDto> opponentDeck = d.getOpponentDeck().stream().map(books::get).filter(Objects::nonNull).map(this::deckBook).toList();

        Long myBook = iAmChallenger ? d.getBookForChallenger() : d.getBookForOpponent();
        Long theirBook = iAmChallenger ? d.getBookForOpponent() : d.getBookForChallenger();
        DeckBookDto bookForMe = myBook == null || books.get(myBook) == null ? null : deckBook(books.get(myBook));
        DeckBookDto bookForThem = theirBook == null || books.get(theirBook) == null ? null : deckBook(books.get(theirBook));

        String action = switch (d.getStatus()) {
            case INVITED -> iAmChallenger ? "WAIT" : "RESPOND";
            case PICKING -> iAmChallenger ? "PICK" : "WAIT";
            case ACTIVE -> iPlayed ? "WAIT" : "PLAY";
            default -> "DONE";
        };
        boolean iWon = d.getWinner() != null && d.getWinner().getId().equals(me.getId());

        return new DuelDto(d.getId(), d.getStatus().name(), d.getStatus().getLabel(), d.getStatus().isOpen(),
                player(d.getChallenger()), player(d.getOpponent()), iAmChallenger,
                d.getChallengerXp(), d.getOpponentXp(), splitTypes(d.getChallengerItems()), splitTypes(d.getOpponentItems()),
                challengerDeck, opponentDeck, bookForMe, bookForThem, action, iPlayed, theyPlayed,
                d.getDeadline(), d.getFinishedAt(), iWon, d.getWinner() == null ? null : d.getWinner().getUsername(),
                d.getDroppedItem(),
                over && mine != null ? mine.getCorrectCount() : null, over && theirs != null ? theirs.getCorrectCount() : null,
                over && mine != null ? mine.getTotalMillis() : null, over && theirs != null ? theirs.getTotalMillis() : null);
    }
}
