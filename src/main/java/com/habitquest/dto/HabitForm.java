package com.habitquest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Getter
@Setter
public class HabitForm {

    @NotBlank(message = "Give your habit a name")
    @Size(max = 60, message = "Keep the name under 60 characters")
    private String name;

    @Size(max = 120, message = "Keep the note under 120 characters")
    private String description;

    private String icon = "book";

    /** DayOfWeek names. All seven days are selected by default. */
    private List<String> days = new ArrayList<>(
            Arrays.stream(DayOfWeek.values()).map(Enum::name).toList());
}
