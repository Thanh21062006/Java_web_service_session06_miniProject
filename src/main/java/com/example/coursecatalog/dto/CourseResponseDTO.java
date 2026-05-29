package com.example.coursecatalog.dto;

import com.example.coursecatalog.entity.Course;

public record CourseResponseDTO(
        Long id,
        String name,
        String description,
        Double price,
        String imageUrl
) {
    public static CourseResponseDTO fromEntity(Course course) {
        return new CourseResponseDTO(
                course.getId(),
                course.getName(),
                course.getDescription(),
                course.getPrice(),
                course.getImageUrl()
        );
    }
}
