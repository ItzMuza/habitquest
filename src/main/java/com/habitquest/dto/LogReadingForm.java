package com.habitquest.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LogReadingForm {

    @NotNull(message = "Enter how many minutes you read")
    @Min(value = 1, message = "At least 1 minute")
    @Max(value = 600, message = "Enter a number between 1 and 600")
    private Integer minutes;

    @NotNull(message = "Enter your current page")
    @Min(value = 0, message = "Page cannot be negative")
    private Integer currentPage;
}
