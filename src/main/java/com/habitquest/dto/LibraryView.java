package com.habitquest.dto;

import com.habitquest.model.UserBook;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class LibraryView {
    private ReadingSummary summary;

    private int countAll;
    private int countReading;
    private int countWanted;
    private int countFinished;

    private List<UserBook> cards;
    private int page;
    private int totalPages;
    private int totalItems;
    private int from;
    private int to;

    private int yearFinished;
    private int yearGoal;
    private int yearPercent;
    private int year;
}
