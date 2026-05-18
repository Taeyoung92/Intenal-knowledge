package io.github.tylee.kknowledgeapp.repository;

import io.github.tylee.kknowledgeapp.domain.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, UUID> {
    /**
     * 하이브리드 검색 (Vector Similarity + LTree Filtering)
     * * 1. path_full <@ cast(:path as ltree): 입력된 path가 문서 경로의 상위 경로인지 확인 (계층 필터링)
     * - :path가 NULL이면 필터링 없이 전체 검색
     * 2. embedding <=> cast(:vector as vector): 코사인 유사도 거리 계산 (거리가 짧을수록 유사함)
     * 3. ORDER BY ... LIMIT: 가장 유사한 상위 N개 문서 반환
     * * 주의: nativeQuery = true를 사용하여 PostgreSQL 전용 문법을 직접 사용합니다.
     */
    @Query(value = """
            SELECT * FROM document_chunks 
            WHERE (:path IS NULL OR path_full <@ cast(:path as ltree))
            ORDER BY embedding <=> cast(:vector as vector)
            LIMIT :limit
            """, nativeQuery = true)
    List<DocumentChunk> findSimilarChunks(
            @Param("vector") String vectorStr, // 벡터는 문자열 포맷('[0.1, 0.2, ...]')으로 전달
            @Param("path") String path,        // 검색할 폴더 경로 (예: 'root.hr')
            @Param("limit") int limit          // 반환할 결과 개수
    );
}