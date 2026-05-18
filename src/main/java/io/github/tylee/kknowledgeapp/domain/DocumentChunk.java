package io.github.tylee.kknowledgeapp.domain;

import io.github.tylee.kknowledgeapp.util.VectorConverter;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "document_chunks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private KnowledgeDocument document;

    @Column(columnDefinition = "text", nullable = false)
    private String content;

    /**
     * pgvector의 vector 타입 매핑
     * Hibernate의 기본 타입 추론 대신 Converter를 사용하여 String <-> float[] 변환을 직접 수행합니다.
     * BGE-M3 모델 기준 1024 차원으로 설정합니다.
     */
    @Column(columnDefinition = "vector(1024)")
    @Convert(converter = VectorConverter.class)
    @ColumnTransformer(write = "?::vector")
    private float[] embedding;

    /**
     * PostgreSQL ltree 타입 매핑
     * 문자열을 DB에 저장할 때 ltree로 변환(?::ltree)하도록 설정
     */
    @Column(columnDefinition = "ltree")
    @ColumnTransformer(write = "?::ltree")
    private String pathFull;

    private Integer chunkIndex;
}