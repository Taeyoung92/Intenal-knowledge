package io.github.tylee.kknowledgeapp.stream;

import io.github.tylee.kknowledgeapp.domain.DocumentChunk;
import io.github.tylee.kknowledgeapp.domain.KnowledgeDocument;
import io.github.tylee.kknowledgeapp.dto.DocumentEvent;
import io.github.tylee.kknowledgeapp.repository.DocumentChunkRepository;
import io.github.tylee.kknowledgeapp.repository.KnowledgeDocumentRepository;
import io.github.tylee.kknowledgeapp.service.ChunkingService;
import io.github.tylee.kknowledgeapp.service.EmbeddingService;
import io.github.tylee.kknowledgeapp.service.TextExtractionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.ObjectRecord;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentConsumer implements StreamListener<String, ObjectRecord<String, DocumentEvent>> {

    private final TextExtractionService textExtractionService;
    private final ChunkingService chunkingService; // 여기서 주입받습니다.
    private final EmbeddingService embeddingService;
    private final KnowledgeDocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;

    @Override
    @Transactional
    public void onMessage(ObjectRecord<String, DocumentEvent> message) {
        DocumentEvent event = message.getValue();
        log.info("이벤트 수신 및 처리 시작: ID={}, File={}", event.getDocumentId(), event.getFileName());

        try {
            // 0. 문서 정보 조회
            KnowledgeDocument document = documentRepository.findById(event.getDocumentId())
                    .orElseThrow(() -> new RuntimeException("Document not found"));

            // 1. 텍스트 추출 (Apache Tika)
            String extractedText = textExtractionService.extractText(event.getStorageUrl());
            if (extractedText == null || extractedText.isBlank()) {
                log.warn("추출된 텍스트가 없습니다. 처리를 중단합니다.");
                return;
            }

            // 2. 청킹
            List<String> textChunks = chunkingService.splitText(extractedText);

            // 3. 임베딩 및 저장 (Embedding & Save)
            List<DocumentChunk> chunksToSave = new ArrayList<>();
            for (int i = 0; i < textChunks.size(); i++) {
                String chunkContent = textChunks.get(i);

                // 텍스트를 벡터로 변환
                float[] vector = embeddingService.generateEmbedding(chunkContent);

                // 엔티티 생성
                DocumentChunk chunk = DocumentChunk.builder()
                        .document(document)
                        .content(chunkContent)
                        .embedding(vector)
                        .pathFull(event.getFolderPath()) // ltree 경로 저장
                        .chunkIndex(i)
                        .build();

                chunksToSave.add(chunk);
            }

            // 청크 일괄 저장
            chunkRepository.saveAll(chunksToSave);

            // (선택) 문서 상태를 COMPLETED로 변경하는 로직을 추가할 수 있습니다.
            log.info("문서 처리 완료: 총 {}개의 청크가 벡터화되어 저장되었습니다.", chunksToSave.size());

        } catch (Exception e) {
            log.error("문서 처리 중 오류 발생: {}", event.getFileName(), e);
        }
    }
}