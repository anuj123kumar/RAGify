package com.ai.RAGify.controller;

import com.ai.RAGify.pojo.QueryResult;
import com.ai.RAGify.service.QueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class QueryController {

    private final QueryService queryService;

    @PostMapping("/query")
    public ResponseEntity<QueryResult> query(@RequestBody Map<String, String> request){
        String query = request.get("query");
        QueryResult queryResult = queryService.queryDocument(query);
        return ResponseEntity.ok(queryResult);
    }
}
