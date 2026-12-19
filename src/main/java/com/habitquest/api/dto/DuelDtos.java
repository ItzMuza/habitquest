package com.habitquest.api.dto;

import com.habitquest.api.dto.ItemDtos.ItemDto;
import com.habitquest.api.dto.QuizDtos.QuestionDto;

import java.time.LocalDateTime;
import java.util.List;

/** All JSON shapes of the Duel Arena, in one file. */
public final class DuelDtos {

    private DuelDtos() {}

    public record PlayerDto(Long id, String username, String initials, int level, String levelTitle) {}

    /** A finished book with a medal, shown in a deck. */
    public record DeckBookDto(Long id, String title, String author, String coverColor, String medal) {}

    public record DuelDto(
            Long id, String status, String statusLabel, boolean open,
            PlayerDto challenger, PlayerDto opponent, boolean iAmChallenger,
            int challengerXp, int opponentXp, List<String> challengerItems, List<String> opponentItems,
            List<DeckBookDto> challengerDeck, List<DeckBookDto> opponentDeck,
            /** The book I must answer about, once it is chosen. */
            DeckBookDto bookForMe, DeckBookDto bookForThem,
            /** RESPOND, PICK, PLAY, WAIT or DONE: what this player can do next. */
            String myAction,
            boolean iPlayed, boolean theyPlayed,
            LocalDateTime deadline, LocalDateTime finishedAt,
            boolean iWon, String winnerName, String droppedItem,
            Integer myCorrect, Integer theirCorrect, Long myMillis, Long theirMillis) {}

    public record DuelsDto(int won, int played, List<DuelDto> active, List<DuelDto> past) {}

    /** What the challenge dialog needs: books that can enter a deck, available items and the XP limit. */
    public record DuelOptionsDto(int xp, int maxXpBet, int maxDeck, int maxItems,
                                 List<DeckBookDto> books, List<ItemDto> items) {}

    public record ChallengeRequest(Long opponentId, List<Long> deckBookIds, int betXp, List<Long> betItemIds) {}

    /** accept=false declines. When accepting: your deck, the book the challenger must answer about, and your items. */
    public record RespondRequest(boolean accept, List<Long> deckBookIds, Long pickBookId, List<Long> betItemIds) {}

    public record PickRequest(Long bookId) {}

    public record DuelQuizDto(Long duelId, String title, String author, String coverColor,
                              int secondsPerQuestion, List<QuestionDto> questions) {}

    /** millis = how long the player took for this question (the server clamps it to the time limit). */
    public record DuelAnswerDto(Long questionId, Integer optionId, Integer millis) {}

    public record DuelSubmitRequest(List<DuelAnswerDto> answers) {}

    public record DuelPlayResultDto(int correct, int total, long totalMillis, DuelDto duel) {}
}
