package io.github.tylee.kknowledgeapp.dto;

import lombok.Data;

@Data
public class SearchRequest {
    private String query;       // 사용자의 질문
    private String folderPath;  // 검색 범위를 제한할 폴더 경로 (Optional)
    private int topK = 3;       // 가져올 문서 개수 (기본 3개)
}