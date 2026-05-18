package io.github.tylee.kknowledgeapp.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;

    /**
     * 텍스트 조각을 받아 벡터(float[])로 변환합니다.
     * Ollama (bge-m3) 모델을 사용합니다.
     */
    public float[] generateEmbedding(String text) {
        try {
            // 1. 명시적인 옵션과 함께 요청 객체 생성
            EmbeddingRequest request = new EmbeddingRequest(
                    List.of(text),
                    OllamaOptions.create().withModel("bge-m3")
            );

            // 2. 모델 호출
            EmbeddingResponse response = embeddingModel.call(request);

            // 3. 결과 추출
            // Spring AI 최신 버전에서는 getOutput()이 이미 float[] 타입을 반환합니다.
            // 따라서 별도의 변환 과정 없이 바로 반환하면 됩니다.
            float[] embedding = response.getResult().getOutput();

            return embedding;

        } catch (Exception e) {
            log.error("임베딩 생성 실패: {}", text.substring(0, Math.min(50, text.length())), e);
            throw new RuntimeException("Embedding generation failed", e);
        }
    }
}