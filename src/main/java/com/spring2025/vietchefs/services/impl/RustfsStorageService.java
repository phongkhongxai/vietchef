package com.spring2025.vietchefs.services.impl;

import com.spring2025.vietchefs.models.exception.VchefApiException;
import com.spring2025.vietchefs.models.payload.responseModel.RustfsFileResponse;
import com.spring2025.vietchefs.services.MediaAccess;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.ListObjectsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.http.Method;
import io.minio.messages.Item;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class RustfsStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp",
            "image/gif",
            "video/mp4",
            "video/webm",
            "video/quicktime",
            "video/x-msvideo"
    );

    private final MinioClient minioClient;

    @Value("${storage.s3.bucket:${minio.bucket-name:vietchefs-media}}")
    private String bucketName;

    @Value("${storage.media-public-origin:}")
    private String mediaPublicOrigin;

    @Value("${minio.presigned-url-expiry-seconds:3600}")
    private int presignedUrlExpirySeconds;

    public RustfsFileResponse uploadMedia(MultipartFile file, String folder) {
        validateMediaFile(file);
        ensureBucketExists();

        String objectName = buildObjectName(file.getOriginalFilename(), folder);
        String contentType = file.getContentType();

        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(contentType)
                            .build()
            );

            return RustfsFileResponse.builder()
                    .bucket(bucketName)
                    .objectName(objectName)
                    .fileName(file.getOriginalFilename())
                    .contentType(contentType)
                    .size(file.getSize())
                    .url(buildPublicUrl(objectName))
                    .presignedUrl(getPresignedUrl(objectName))
                    .build();
        } catch (Exception e) {
            log.error("Upload media to RustFS failed: {}", e.getMessage(), e);
            throw new VchefApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error uploading media to RustFS");
        }
    }

    public InputStream download(String objectName) {
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );
        } catch (Exception e) {
            log.error("Download media from RustFS failed: {}", e.getMessage(), e);
            throw new VchefApiException(HttpStatus.NOT_FOUND, "File not found");
        }
    }

    public RustfsFileResponse getFileInfo(String objectName) {
        try {
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );

            return RustfsFileResponse.builder()
                    .bucket(bucketName)
                    .objectName(objectName)
                    .fileName(extractFileName(objectName))
                    .contentType(stat.contentType())
                    .size(stat.size())
                    .url(buildPublicUrl(objectName))
                    .presignedUrl(getPresignedUrl(objectName))
                    .lastModified(stat.lastModified())
                    .build();
        } catch (Exception e) {
            log.error("Get RustFS file info failed: {}", e.getMessage(), e);
            throw new VchefApiException(HttpStatus.NOT_FOUND, "File not found");
        }
    }

    public List<RustfsFileResponse> listFiles(String prefix) {
        ensureBucketExists();

        List<RustfsFileResponse> files = new ArrayList<>();
        String normalizedPrefix = StringUtils.hasText(prefix) ? normalizePrefix(prefix) : "";

        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(bucketName)
                            .prefix(normalizedPrefix)
                            .recursive(true)
                            .build()
            );

            for (Result<Item> result : results) {
                Item item = result.get();
                files.add(RustfsFileResponse.builder()
                        .bucket(bucketName)
                        .objectName(item.objectName())
                        .fileName(extractFileName(item.objectName()))
                        .size(item.size())
                        .url(buildPublicUrl(item.objectName()))
                        .lastModified(item.lastModified())
                        .build());
            }

            return files;
        } catch (Exception e) {
            log.error("List RustFS files failed: {}", e.getMessage(), e);
            throw new VchefApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error listing media files");
        }
    }

    public void delete(String objectName) {
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );
        } catch (Exception e) {
            log.error("Delete RustFS file failed: {}", e.getMessage(), e);
            throw new VchefApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error deleting media file");
        }
    }

    public String getPresignedUrl(String objectName) {
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(bucketName)
                            .object(objectName)
                            .expiry(presignedUrlExpirySeconds)
                            .build()
            );
        } catch (Exception e) {
            log.error("Generate RustFS presigned URL failed: {}", e.getMessage(), e);
            throw new VchefApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error generating media URL");
        }
    }

    public String buildPublicUrl(String objectName) {
        String encodedObjectName = UriUtils.encodePath(objectName, StandardCharsets.UTF_8);
        return mediaPublicOrigin.replaceAll("/+$", "") + MediaAccess.DOWNLOAD_PATH + encodedObjectName;
    }

    private void ensureBucketExists() {
        try {
            boolean found = minioClient.bucketExists(
                    BucketExistsArgs.builder()
                            .bucket(bucketName)
                            .build()
            );

            if (!found) {
                minioClient.makeBucket(
                        MakeBucketArgs.builder()
                                .bucket(bucketName)
                                .build()
                );
            }
        } catch (Exception e) {
            log.error("Ensure RustFS bucket failed: {}", e.getMessage(), e);
            throw new VchefApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error preparing RustFS bucket");
        }
    }

    private void validateMediaFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new VchefApiException(HttpStatus.BAD_REQUEST, "File is empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new VchefApiException(HttpStatus.BAD_REQUEST, "Only image and video files are allowed");
        }
    }

    private String buildObjectName(String originalFilename, String folder) {
        LocalDate today = LocalDate.now();
        String normalizedFolder = StringUtils.hasText(folder) ? normalizePrefix(folder) : "media/";
        String safeFilename = sanitizeFilename(originalFilename);

        return normalizedFolder
                + today.getYear() + "/"
                + String.format("%02d", today.getMonthValue()) + "/"
                + String.format("%02d", today.getDayOfMonth()) + "/"
                + UUID.randomUUID() + "-" + safeFilename;
    }

    private String normalizePrefix(String prefix) {
        return prefix.replace("\\", "/")
                .replaceAll("^/+", "")
                .replaceAll("/+$", "") + "/";
    }

    private String sanitizeFilename(String originalFilename) {
        String filename = StringUtils.hasText(originalFilename) ? originalFilename : "file";
        filename = filename.substring(filename.lastIndexOf('\\') + 1);
        filename = filename.substring(filename.lastIndexOf('/') + 1);
        filename = Normalizer.normalize(filename, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9._-]", "-")
                .replaceAll("-+", "-");

        return StringUtils.hasText(filename) ? filename : "file";
    }

    private String extractFileName(String objectName) {
        int slashIndex = objectName.lastIndexOf('/');
        return slashIndex >= 0 ? objectName.substring(slashIndex + 1) : objectName;
    }
}
