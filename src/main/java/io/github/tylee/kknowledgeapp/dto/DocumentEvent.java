package io.github.tylee.kknowledgeapp.dto;

import lombok.*;

import java.io.Serializable;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class DocumentEvent implements Serializable {
    private Long documentId;
    private String fileName;
    private String folderPath;
    private String storageUrl;
}