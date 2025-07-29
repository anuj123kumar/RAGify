package com.ai.RAGify.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Builder
@AllArgsConstructor
@RequiredArgsConstructor
public class QueryLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String query;

    @Column(columnDefinition = "TEXT")
    private String answer;

    @ElementCollection
    @CollectionTable(name = "query_citations", joinColumns = @JoinColumn(name = "query_log_id"))
    @Column(name = "document_chunk_id")
    private List<Long> citedChunkIds;

    @Column
    private String citationText;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false)
    private Long processingTimeMs;

    @Column(nullable = false)
    private boolean successful;

    @Column
    private String errorMessage;

    @Column
    private Integer tokenCount;

    @Column
    private String modelUsed;
}
