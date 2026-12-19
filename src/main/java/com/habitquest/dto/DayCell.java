package com.habitquest.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** One circle in the "Your week is taking shape" card. */
@Getter
@AllArgsConstructor
public class DayCell {
    private String label;
    private boolean done;
    private boolean today;
}
