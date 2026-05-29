package com.example.coursecatalog.service;

import com.example.coursecatalog.exception.BadRequestException;
import com.example.coursecatalog.exception.FileStorageException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    private final Path uploadDir;

    public FileStorageService(@Value("${file.upload-dir:./uploads}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();

        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException ex) {
            throw new FileStorageException("Could not create upload directory", ex);
        }
    }

    public String storeImage(MultipartFile file) {
        validateImage(file);

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());
        String extension = StringUtils.getFilenameExtension(originalFilename);
        if (!StringUtils.hasText(extension)) {
            throw new BadRequestException("Only JPG and PNG images are allowed");
        }

        String normalizedExtension = extension.toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(normalizedExtension)) {
            throw new BadRequestException("Only JPG and PNG images are allowed");
        }

        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException ex) {
            throw new FileStorageException("Could not read uploaded file", ex);
        }

        try {
            if (ImageIO.read(new ByteArrayInputStream(fileBytes)) == null) {
                throw new BadRequestException("Uploaded file is not a valid image");
            }
        } catch (IOException ex) {
            throw new FileStorageException("Could not validate uploaded image", ex);
        }

        String storedFileName = UUID.randomUUID() + "." + normalizedExtension;
        Path target = uploadDir.resolve(storedFileName).normalize();

        if (!target.startsWith(uploadDir)) {
            throw new FileStorageException("Invalid file path");
        }

        try {
            Files.write(target, fileBytes);
        } catch (IOException ex) {
            throw new FileStorageException("Could not store uploaded file", ex);
        }

        return "/uploads/" + storedFileName;
    }

    public void deleteIfExists(String imageUrl) {
        if (!StringUtils.hasText(imageUrl)) {
            return;
        }

        String fileName = extractFileName(imageUrl);
        if (!StringUtils.hasText(fileName)) {
            return;
        }

        Path target = uploadDir.resolve(fileName).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new FileStorageException("Invalid file path");
        }

        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            throw new FileStorageException("Could not delete file", ex);
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("file is required");
        }
    }

    private String extractFileName(String imageUrl) {
        String normalized = imageUrl.replace('\\', '/');
        int index = normalized.lastIndexOf('/');
        return index >= 0 ? normalized.substring(index + 1) : normalized;
    }
}
