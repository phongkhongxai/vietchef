package com.spring2025.vietchefs.models.payload.responseModel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RustfsFileResponse {
    private String bucket;
    private String objectName;
    private String fileName;
    private String contentType;
    private Long size;
    private String url;
    private String presignedUrl;
    private ZonedDateTime lastModified;
}
