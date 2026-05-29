package com.example.coursecatalog.service;

import com.example.coursecatalog.dto.CoursePatchDTO;
import com.example.coursecatalog.dto.CourseRequestDTO;
import com.example.coursecatalog.dto.CourseResponseDTO;
import com.example.coursecatalog.entity.Course;
import com.example.coursecatalog.exception.BadRequestException;
import com.example.coursecatalog.exception.ResourceNotFoundException;
import com.example.coursecatalog.repository.CourseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final FileStorageService fileStorageService;

    public CourseServiceImpl(CourseRepository courseRepository, FileStorageService fileStorageService) {
        this.courseRepository = courseRepository;
        this.fileStorageService = fileStorageService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CourseResponseDTO> getAll(Pageable pageable) {
        return courseRepository.findAll(pageable).map(CourseResponseDTO::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponseDTO getById(Long id) {
        return CourseResponseDTO.fromEntity(findCourse(id));
    }

    @Override
    @Transactional
    public CourseResponseDTO create(CourseRequestDTO request) {
        Course course = new Course(
                request.name().trim(),
                normalizeDescription(request.description()),
                request.price()
        );

        return CourseResponseDTO.fromEntity(courseRepository.save(course));
    }

    @Override
    @Transactional
    public CourseResponseDTO update(Long id, CourseRequestDTO request) {
        Course course = findCourse(id);
        course.setName(request.name().trim());
        course.setDescription(normalizeDescription(request.description()));
        course.setPrice(request.price());
        return CourseResponseDTO.fromEntity(courseRepository.save(course));
    }

    @Override
    @Transactional
    public CourseResponseDTO patch(Long id, CoursePatchDTO request) {
        Course course = findCourse(id);

        if (request.name() != null) {
            String name = request.name().trim();
            if (name.isEmpty()) {
                throw new BadRequestException("name must not be blank");
            }
            course.setName(name);
        }

        if (request.description() != null) {
            course.setDescription(normalizeDescription(request.description()));
        }

        if (request.price() != null) {
            if (request.price() <= 0) {
                throw new BadRequestException("price must be greater than 0");
            }
            course.setPrice(request.price());
        }

        return CourseResponseDTO.fromEntity(courseRepository.save(course));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Course course = findCourse(id);
        courseRepository.delete(course);
        if (StringUtils.hasText(course.getImageUrl())) {
            try {
                fileStorageService.deleteIfExists(course.getImageUrl());
            } catch (RuntimeException ignored) {
                // Best-effort cleanup. The API resource is already removed from the database.
            }
        }
    }

    @Override
    @Transactional
    public CourseResponseDTO uploadImage(Long id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("file is required");
        }

        Course course = findCourse(id);
        String oldImageUrl = course.getImageUrl();
        String newImageUrl = fileStorageService.storeImage(file);

        course.setImageUrl(newImageUrl);
        Course savedCourse;
        try {
            savedCourse = courseRepository.save(course);
        } catch (RuntimeException ex) {
            try {
                fileStorageService.deleteIfExists(newImageUrl);
            } catch (RuntimeException ignored) {
                // Best-effort cleanup if the database write fails.
            }
            throw ex;
        }

        if (StringUtils.hasText(oldImageUrl)) {
            try {
                fileStorageService.deleteIfExists(oldImageUrl);
            } catch (RuntimeException ignored) {
                // Best-effort cleanup. The course now points to the new image.
            }
        }

        return CourseResponseDTO.fromEntity(savedCourse);
    }

    @Override
    @Transactional
    public void deleteImage(Long id) {
        Course course = findCourse(id);

        if (!StringUtils.hasText(course.getImageUrl())) {
            throw new ResourceNotFoundException("Course image not found for id " + id);
        }

        String oldImageUrl = course.getImageUrl();
        course.setImageUrl(null);
        courseRepository.save(course);

        try {
            fileStorageService.deleteIfExists(oldImageUrl);
        } catch (RuntimeException ignored) {
            // Best-effort cleanup. The database state is already correct.
        }
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));
    }

    private String normalizeDescription(String description) {
        return StringUtils.hasText(description) ? description.trim() : null;
    }
}
