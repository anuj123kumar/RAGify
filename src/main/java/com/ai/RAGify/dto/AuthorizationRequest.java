package com.ai.RAGify.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
@AllArgsConstructor
public class AuthorizationRequest {
    private String token;
    private String action; // "UPLOAD", "QUERY"
    private String documentOwner;
    private Long targetDocumentId;
}
