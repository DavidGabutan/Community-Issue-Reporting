package edu.cit.gabutan.report.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Service
public class ImageValidationService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    public ValidatedImage validate(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                "Please select a photo."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                "Photo must not exceed 5 MB."
            );
        }

        try (InputStream input = file.getInputStream()) {

            byte[] signature = input.readNBytes(8);

            String contentType = detectImageType(signature);

            if (contentType == null) {
                throw new IllegalArgumentException(
                    "Only valid JPG, JPEG, and PNG images are allowed."
                );
            }

            return new ValidatedImage(
                contentType,
                sanitizeFileName(file.getOriginalFilename())
            );

        } catch (IOException ex) {

            throw new IllegalArgumentException(
                "Unable to read the uploaded photo."
            );
        }
    }

    private String detectImageType(byte[] signature) {

        // JPEG signature: FF D8 FF
        if (signature.length >= 3
                && (signature[0] & 0xFF) == 0xFF
                && (signature[1] & 0xFF) == 0xD8
                && (signature[2] & 0xFF) == 0xFF) {

            return "image/jpeg";
        }

        // PNG signature
        byte[] pngSignature = {
            (byte) 0x89, 0x50, 0x4E, 0x47,
            0x0D, 0x0A, 0x1A, 0x0A
        };

        if (signature.length >= 8) {

            boolean isPng = true;

            for (int i = 0; i < 8; i++) {
                if (signature[i] != pngSignature[i]) {
                    isPng = false;
                    break;
                }
            }

            if (isPng) {
                return "image/png";
            }
        }

        return null;
    }

    private String sanitizeFileName(String fileName) {

        if (fileName == null || fileName.isBlank()) {
            return "uploaded-image";
        }

        // Remove any supplied directory path.
        String safeName = fileName.replace("\\", "/");

        safeName = safeName.substring(
            safeName.lastIndexOf("/") + 1
        );

        // Remove potentially unsafe characters.
        safeName = safeName.replaceAll(
            "[^a-zA-Z0-9._-]",
            "_"
        );

        if (safeName.length() > 255) {
            safeName = safeName.substring(0, 255);
        }

        return safeName;
    }

    public record ValidatedImage(
        String contentType,
        String originalFileName
    ) {}
}