package com.habitquest.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BookForm {

    @NotBlank(message = "Enter the book title")
    @Size(max = 150, message = "Keep the title under 150 characters")
    private String title;

    @NotBlank(message = "Enter the author")
    @Size(max = 100, message = "Keep the author under 100 characters")
    private String author;

    @Size(max = 50, message = "Keep the genre under 50 characters")
    private String genre;

    @NotNull(message = "Enter the number of pages")
    @Min(value = 1, message = "A book has at least 1 page")
    @Max(value = 5000, message = "Maximum is 5000 pages")
    private Integer totalPages;

    /** WANT_TO_READ, READING or FINISHED */
    private String status = "READING";
}
