package com.ai.RAGify.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
@AllArgsConstructor
public class QueryResult {
    private String query;
    private String answer;
    private String citations;
    private long processingTimeMs;
}
