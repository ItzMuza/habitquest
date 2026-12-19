package com.habitquest.dto;

import com.habitquest.model.Habit;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class HabitRow {
    private Habit habit;
    private boolean done;
}
