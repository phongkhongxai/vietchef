package com.spring2025.vietchefs.controllers;

import com.spring2025.vietchefs.models.payload.responseModel.ApiResponse;
import com.spring2025.vietchefs.models.payload.responseModel.RustfsFileResponse;
import com.spring2025.vietchefs.services.MediaAccess;
import com.spring2025.vietchefs.services.impl.RustfsStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
public class MediaController {

    private final RustfsStorageService rustfsStorageService;
    private final MediaAccess mediaAccess;

    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CHEF', 'ADMIN', 'CUSTOMER')")
    @Operation(summary = "Upload an image or video")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<RustfsFileResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "media") String folder,
            @RequestParam(value = "recipient", required = false) String recipient
    ) {
        RustfsFileResponse response = rustfsStorageService.uploadMedia(file, mediaAccess.uploadFolder(folder, recipient));

        return new ResponseEntity<>(
                ApiResponse.<RustfsFileResponse>builder()
                        .success(true)
                        .message("Upload media successfully")
                        .data(response)
                        .build(),
                HttpStatus.CREATED
        );
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<RustfsFileResponse>>> list(
            @RequestParam(value = "prefix", required = false) String prefix
    ) {
        List<RustfsFileResponse> files = rustfsStorageService.listFiles(prefix);

        return ResponseEntity.ok(
                ApiResponse.<List<RustfsFileResponse>>builder()
                        .success(true)
                        .message("Get media files successfully")
                        .data(files)
                        .build()
        );
    }

    @GetMapping("/info/{*objectName}")
    public ResponseEntity<ApiResponse<RustfsFileResponse>> info(@PathVariable String objectName) {
        String name = stripLeadingSlash(objectName);
        mediaAccess.requireRead(name);
        RustfsFileResponse fileInfo = rustfsStorageService.getFileInfo(name);

        return ResponseEntity.ok(
                ApiResponse.<RustfsFileResponse>builder()
                        .success(true)
                        .message("Get media file successfully")
                        .data(fileInfo)
                        .build()
        );
    }

    @GetMapping("/download/{*objectName}")
    public ResponseEntity<InputStreamResource> download(@PathVariable String objectName) {
        String normalizedObjectName = stripLeadingSlash(objectName);
        mediaAccess.requireRead(normalizedObjectName);
        RustfsFileResponse fileInfo = rustfsStorageService.getFileInfo(normalizedObjectName);
        InputStream inputStream = rustfsStorageService.download(normalizedObjectName);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileInfo.getContentType()))
                .contentLength(fileInfo.getSize())
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(fileInfo.getFileName())
                                .build()
                                .toString())
                .body(new InputStreamResource(inputStream));
    }

    @GetMapping("/presigned-url/{*objectName}")
    public ResponseEntity<ApiResponse<String>> presignedUrl(@PathVariable String objectName) {
        String name = stripLeadingSlash(objectName);
        mediaAccess.requireRead(name);
        String url = rustfsStorageService.getPresignedUrl(name);

        return ResponseEntity.ok(
                ApiResponse.<String>builder()
                        .success(true)
                        .message("Generate presigned URL successfully")
                        .data(url)
                        .build()
        );
    }

    @SecurityRequirement(name = "Bearer Authentication")
    @PreAuthorize("hasAnyRole('CHEF', 'ADMIN', 'CUSTOMER')")
    @DeleteMapping("/{*objectName}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String objectName) {
        String name = stripLeadingSlash(objectName);
        mediaAccess.requireDelete(name);
        rustfsStorageService.delete(name);

        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Delete media file successfully")
                        .build()
        );
    }

    private String stripLeadingSlash(String value) {
        return value == null ? "" : value.replaceAll("^/+", "");
    }
}
