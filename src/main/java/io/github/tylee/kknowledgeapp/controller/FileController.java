package io.github.tylee.kknowledgeapp.controller;

import io.github.tylee.kknowledgeapp.dto.UploadResponse;
import io.github.tylee.kknowledgeapp.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
public class FileController {

    private final DocumentService documentService;

    /**
     * 파일 업로드 엔드포인트
     * 수정됨: 단순 Long ID 대신 상세 정보를 담은 UploadResponse 객체를 반환합니다.
     */
    @PostMapping("/upload")
    public ResponseEntity<UploadResponse> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("folderPath") String folderPath) throws IOException {

        UploadResponse response = documentService.uploadAndRegister(file, folderPath);
        return ResponseEntity.ok(response);
    }
}