package com.ai.RAGify.model;

import com.ai.RAGify.enums.DocumentType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Builder
@Data
@Getter
@Setter
@AllArgsConstructor
@RequiredArgsConstructor
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private Long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentType documentType;

    @Column(nullable = false)
    private boolean processed;

    @Column(nullable = false)
    private int chunkCount;

    @Column
    private String processingError;

    @Column
    private Long uploadedBy;

}
