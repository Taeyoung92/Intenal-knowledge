package io.github.tylee.kknowledgeapp.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class SearchResponse {
    private String answer;      // LLM이 생성한 답변
    private List<Source> sources; // 참고한 문서 출처

    @Data
    @Builder
    public static class Source {
        private String content;
        private String path;
        private double score; // 유사도 점수
    }
}