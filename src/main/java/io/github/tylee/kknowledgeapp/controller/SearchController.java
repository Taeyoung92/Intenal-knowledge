package io.github.tylee.kknowledgeapp.controller;

import io.github.tylee.kknowledgeapp.dto.SearchRequest;
import io.github.tylee.kknowledgeapp.dto.SearchResponse;
import io.github.tylee.kknowledgeapp.service.RAGService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SearchController {

    private final RAGService ragService;

    @PostMapping("/search")
    public ResponseEntity<SearchResponse> search(@RequestBody SearchRequest request) {
        SearchResponse response = ragService.searchAndAnswer(request);
        return ResponseEntity.ok(response);
    }
}