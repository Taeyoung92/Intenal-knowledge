package io.github.tylee.kknowledgeapp.service;

import io.github.tylee.kknowledgeapp.domain.DocumentChunk;
import io.github.tylee.kknowledgeapp.dto.SearchRequest;
import io.github.tylee.kknowledgeapp.dto.SearchResponse;
import io.github.tylee.kknowledgeapp.repository.DocumentChunkRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RAGService {

    private final EmbeddingService embeddingService;
    private final DocumentChunkRepository chunkRepository;
    private final ChatModel chatModel;

    @Transactional(readOnly = true)
    public SearchResponse searchAndAnswer(SearchRequest request) {
        log.info("🔍 검색 요청 수신: Query='{}', Path='{}'", request.getQuery(), request.getFolderPath());

        // 1. 질문 벡터화
        float[] queryVector = embeddingService.generateEmbedding(request.getQuery());
        String vectorStr = Arrays.toString(queryVector);

        // 2. 유사 문서 검색
        String searchPath = (request.getFolderPath() != null && !request.getFolderPath().isBlank())
                ? request.getFolderPath() : null;

        long startTime = System.currentTimeMillis();
        List<DocumentChunk> similarChunks = chunkRepository.findSimilarChunks(
                vectorStr,
                searchPath,
                request.getTopK()
        );
        long duration = System.currentTimeMillis() - startTime;

        log.info("✅ 유사 문서 검색 완료: {}개 발견 (소요시간: {}ms)", similarChunks.size(), duration);

        // 3. 검색된 문서가 없으면 조기 반환
        if (similarChunks.isEmpty()) {
            log.warn("⚠️ 검색된 문서 조각이 없어 조기 반환합니다.");
            return SearchResponse.builder()
                    .answer("죄송합니다. 관련된 문서를 찾을 수 없습니다.")
                    .sources(List.of())
                    .build();
        }

        // 4. 프롬프트 컨텍스트 구성
        String context = similarChunks.stream()
                .map(chunk -> String.format("[출처: %s]\n%s", chunk.getDocument().getFileName(), chunk.getContent()))
                .collect(Collectors.joining("\n\n---\n\n"));

        // 5. LLM 답변 생성
        String promptText = """
                당신은 사내 지식 관리 도우미입니다. 사용자의 질문에 대해 아래 제공된 [Context]를 바탕으로 정직하고 유연하게 답변하세요.
                
                [답변 지침]
                1. 기본적인 정보는 반드시 제공된 [Context] 내에서 찾아서 답변하십시오.
                2. 만약 [Context]에 명시된 시간 규정이나 조건의 '반대 개념'에 대해 질문하는 경우, 문맥을 바탕으로 상식적인 수준의 단순 논리 추론(예: "오전 10시~오후 3시 필수 대기" 규정이 있다면 "그 외 시간은 상대적으로 연락이 유연함")을 수행하여 답변을 구성하십시오.
                3. 단, 추론을 할 때는 반드시 추론의 근거가 되는 [Context]의 내용을 함께 언급하십시오. (예: "문서에 따르면 필수 대기 시간이 ~시이므로, 그 외 시간은...")
                4. 아예 관련 정보가 없거나 유출이 불가능하다면 "주어진 문서에서 정보를 찾을 수 없습니다"라고 답하세요.
                5. 답변은 한국어로 정중하게 작성해 주세요.
                
                [Context]
                {context}
                
                [Question]
                {question}
                
                [Answer]
                """;

        PromptTemplate template = new PromptTemplate(promptText);
        String prompt = template.create(Map.of("context", context, "question", request.getQuery()))
                .getContents();

        log.info("🤖 LLM 답변 생성 요청 중... (Context 길이: {}자)", context.length());
        String llmAnswer = chatModel.call(prompt);
        log.info("✅ LLM 답변 생성 완료: {}", llmAnswer);

        // 6. 결과 반환
        List<SearchResponse.Source> sources = similarChunks.stream()
                .map(chunk -> SearchResponse.Source.builder()
                        .content(chunk.getContent())
                        .path(chunk.getDocument().getFileName())
                        .score(0.0)
                        .build())
                .collect(Collectors.toList());

        return SearchResponse.builder()
                .answer(llmAnswer)
                .sources(sources)
                .build();
    }
}