package com.example.coursecatalog.service;

import com.example.coursecatalog.dto.CoursePatchDTO;
import com.example.coursecatalog.dto.CourseRequestDTO;
import com.example.coursecatalog.dto.CourseResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface CourseService {
    Page<CourseResponseDTO> getAll(Pageable pageable);

    CourseResponseDTO getById(Long id);

    CourseResponseDTO create(CourseRequestDTO request);

    CourseResponseDTO update(Long id, CourseRequestDTO request);

    CourseResponseDTO patch(Long id, CoursePatchDTO request);

    void delete(Long id);

    CourseResponseDTO uploadImage(Long id, MultipartFile file);

    void deleteImage(Long id);
}
