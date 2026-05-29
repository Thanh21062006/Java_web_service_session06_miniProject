package com.example.coursecatalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CourseRequestDTO(
        @NotBlank(message = "name is required")
        @Size(max = 255, message = "name must be at most 255 characters")
        String name,
        String description,
        @NotNull(message = "price is required")
        @Positive(message = "price must be greater than 0")
        Double price
) {
}
