package com.spring2025.vietchefs.services.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.spring2025.vietchefs.models.exception.VchefApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class CloudinaryService {
    private final Cloudinary cloudinary;
    public String uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new VchefApiException(
                    HttpStatus.BAD_REQUEST,
                    "File is empty"
            );
        }

        String contentType = file.getContentType();

        if (contentType == null ||
                !(contentType.equals("image/jpeg")
                        || contentType.equals("image/png")
                        || contentType.equals("image/jpg")
                        || contentType.equals("image/webp"))) {

            throw new VchefApiException(
                    HttpStatus.BAD_REQUEST,
                    "Only image files are allowed"
            );
        }

        try {
            String originalFilename = file.getOriginalFilename();

            String publicId = UUID.randomUUID()
                    + "-"
                    + originalFilename;

            Map<?, ?> uploadResult = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "vietchef",
                            "public_id", publicId,
                            "resource_type", "image"
                    )
            );

            return (String) uploadResult.get("secure_url");

        } catch (IOException e) {
            log.error("Upload image to Cloudinary failed: {}", e.getMessage(), e);

            throw new VchefApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error uploading image to Cloudinary"
            );
        }
    }
}
