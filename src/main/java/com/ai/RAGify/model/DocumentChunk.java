package com.ai.RAGify.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@AllArgsConstructor
@Builder
@Setter
@Getter
@RequiredArgsConstructor
public class DocumentChunk {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(nullable = false)
    private int chunkIndex;

    @Column(columnDefinition = "TEXT")
    private String metaData;

    @Column(name = "embedding", columnDefinition = "float8[]")
    private float[] embedding;

    public boolean hasEmbedding() {
        return embedding != null && embedding.length > 0;
    }
}
