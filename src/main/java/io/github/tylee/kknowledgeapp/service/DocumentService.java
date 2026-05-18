package io.github.tylee.kknowledgeapp.service;

import io.github.tylee.kknowledgeapp.domain.KnowledgeDocument;
import io.github.tylee.kknowledgeapp.dto.DocumentEvent;
import io.github.tylee.kknowledgeapp.dto.UploadResponse;
import io.github.tylee.kknowledgeapp.repository.KnowledgeDocumentRepository;
import io.github.tylee.kknowledgeapp.stream.DocumentProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final KnowledgeDocumentRepository documentRepository;
    private final DocumentProducer documentProducer;

    @Value("${app.storage.location}")
    private String storageLocation;

    /**
     * 파일을 저장하고 DB 등록 및 비동기 이벤트를 발행합니다.
     * 반환 타입 변경: Long -> UploadResponse
     */
    @Transactional
    public UploadResponse uploadAndRegister(MultipartFile file, String folderPath) throws IOException {
        // 1. 디렉토리 확인 및 생성
        File directory = new File(storageLocation);
        if (!directory.exists()) {
            directory.mkdirs();
        }

        // 2. 파일 저장 (UUID 적용)
        String originalFileName = file.getOriginalFilename();
        String savedFileName = UUID.randomUUID() + "_" + originalFileName;
        Path targetPath = Paths.get(storageLocation).resolve(savedFileName);

        file.transferTo(targetPath);

        // 3. DB 메타데이터 저장
        KnowledgeDocument doc = KnowledgeDocument.builder()
                .fileName(originalFileName)
                .folderPath(folderPath)
                .storageUrl(targetPath.toString())
                .status(KnowledgeDocument.DocumentStatus.PENDING)
                .creatorId("system_user")
                .build();

        documentRepository.save(doc);

        // 4. Redis Stream 이벤트 발행
        documentProducer.sendEvent(DocumentEvent.builder()
                .documentId(doc.getId())
                .fileName(doc.getFileName())
                .folderPath(doc.getFolderPath())
                .storageUrl(doc.getStorageUrl())
                .build());

        log.info("Uploaded Document ID: {}", doc.getId());

        // 5. UploadResponse 객체 생성 및 반환
        return UploadResponse.builder()
                .documentId(doc.getId())
                .fileName(doc.getFileName())
                .folderPath(doc.getFolderPath())
                .status(doc.getStatus().name())
                .uploadedAt(doc.getCreatedAt())
                .message("성공적으로 업로드되었습니다. 분석 작업이 백그라운드에서 진행됩니다.")
                .build();
    }
}