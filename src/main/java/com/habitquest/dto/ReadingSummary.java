package com.habitquest.dto;

import com.habitquest.model.UserBook;
import lombok.Builder;
import lombok.Getter;

/** Reading info shown on the dashboard and at the top of the library. */
@Getter
@Builder
public class ReadingSummary {
    private UserBook currentBook;
    private int minutesToday;
    private int goal;
    private int bottlePercent;
    private int minutesLeft;
}
