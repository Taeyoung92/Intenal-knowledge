package io.github.tylee.kknowledgeapp.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ChunkingService {

    /**
     * 텍스트를 토큰 단위로 분할합니다.
     * BGE-M3 모델 및 EEVE 모델의 입력 한계를 고려하여 설정합니다.
     */
    public List<String> splitText(String text) {
        // 1. TokenTextSplitter 생성
        // (참고: 생성자 인자 순서와 의미가 버전에 따라 다를 수 있으니 확인 필요)
        TokenTextSplitter splitter = new TokenTextSplitter(800, 400, 100, 10000, true);

        // 2. String -> Document 변환 (Spring AI는 List<Document>를 입력으로 받음)
        List<Document> documents = List.of(new Document(text));

        // 3. 분할 실행 (List<Document> 반환됨)
        List<Document> splitDocuments = splitter.apply(documents);
        // 버전이나 인터페이스에 따라 splitter.split(documents) 일 수도 있습니다.

        // 4. Document -> String 변환 (내용만 추출)
        List<String> chunks = splitDocuments.stream()
                .map(Document::getContent)
                .collect(Collectors.toList());

        log.info("문서 청킹 완료: 원본 길이 {} -> {} 개의 조각 생성", text.length(), chunks.size());

        return chunks;
    }
}