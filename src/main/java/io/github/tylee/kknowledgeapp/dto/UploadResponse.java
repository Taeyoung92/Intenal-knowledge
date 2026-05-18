package io.github.tylee.kknowledgeapp.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UploadResponse {
    private Long documentId;
    private String fileName;
    private String folderPath;
    private String status;
    private LocalDateTime uploadedAt;
    private String message;
}