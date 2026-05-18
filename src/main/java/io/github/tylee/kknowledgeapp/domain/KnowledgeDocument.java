package io.github.tylee.kknowledgeapp.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnTransformer;

import java.time.LocalDateTime;

@Entity
@Table(name = "documents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class KnowledgeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    /**
     * PostgreSQL ltree 타입 매핑
     * @ColumnTransformer: DB에 저장할 때(write) 문자열을 ltree로 변환(?::ltree)하여 실행하도록 지시
     */
    @Column(columnDefinition = "ltree", nullable = false)
    @ColumnTransformer(write = "?::ltree")
    private String folderPath;

    @Column(nullable = false)
    private String storageUrl;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private DocumentStatus status = DocumentStatus.PENDING;

    private String creatorId;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public enum DocumentStatus {
        PENDING, PROCESSING, COMPLETED, FAILED
    }
}