package com.habitquest.api.dto;

import com.habitquest.api.dto.ItemDtos.ItemDropDto;

import java.util.List;

/** All JSON shapes of the quiz, in one file. */
public final class QuizDtos {

    private QuizDtos() {}

    /** An answer option. The id is the original index of the option; the order shown is shuffled. */
    public record OptionDto(int id, String text) {}

    public record QuestionDto(Long id, String text, List<OptionDto> options) {}

    public record QuizDto(Long userBookId, String title, String author, String coverColor,
                          int questionCount, List<QuestionDto> questions) {}

    public record AnswerDto(Long questionId, Integer optionId) {}

    public record SubmitRequest(List<AnswerDto> answers) {}

    /** The right answer is only filled in when the medal was earned, so a retry cannot be copied. */
    public record ReviewDto(Long questionId, String text, boolean correct,
                            Integer selectedOptionId, Integer correctOptionId, List<OptionDto> options) {}

    public record QuizResultDto(int correct, int total, String medal, String medalLabel,
                                int xpAwarded, boolean passed, List<ReviewDto> review,
                                List<AchievementDto> newAchievements, ItemDropDto droppedItem) {}
}
