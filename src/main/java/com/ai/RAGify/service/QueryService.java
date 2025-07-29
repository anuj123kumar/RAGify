package com.ai.RAGify.service;

import com.ai.RAGify.model.Document;
import com.ai.RAGify.model.DocumentChunk;
import com.ai.RAGify.model.QueryLog;
import com.ai.RAGify.pojo.QueryResult;
import com.ai.RAGify.repository.DocumentChunkRepository;
import com.ai.RAGify.repository.QueryLogRepository;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class QueryService {

    private final EmbeddingModel embeddingModel;
    private final DocumentChunkRepository documentChunkRepository;
    private final ChatLanguageModel chatLanguageModel;
    private final QueryLogRepository queryLogRepository;

    private static final int MAX_CHUNKS = 5;
    private static final String PROMPT_TEMPLATE = "You are a helpful assistant answering questions based on the provided context.\n" +
            "Context:\n%s\n\n" +
            "Question: %s\n" +
            "Answer the question based only on the provided context. " +
            "If you don't know the answer or the context doesn't contain the relevant information, " +
            "just say 'I don't find enough information to answer this question in the context provided.' " +
            "Include citations to the relevant chunks in your answer in the format [chunk n]. " +
            "Answer:";

    @Transactional
    public QueryResult queryDocument(String query) {
        long startTime = System.currentTimeMillis();
        boolean successful=false;
        String answer="";
        List<Long> citedChunkIds = new ArrayList<>();
        String citationText = "";
        String errorMessage = null;

        try {
            //converting query to embedding
            float[] embeddings = generateQueryEmbeddings(query);

            //converting float[] to vector string, for native sql
            //String pgVectorString = toPgVectorString(embeddings);

            //finding similar embedding
            List<DocumentChunk> similarChunks = documentChunkRepository.findSimilarChunks(embeddings,MAX_CHUNKS);

            StringBuilder contextBuilder = new StringBuilder();
            if(similarChunks.isEmpty()){
                answer = "No relevant documents found to answer your question.";
            }else{
                // Build context from retrieved chunks
                for(int i=0; i<similarChunks.size(); i++){
                    DocumentChunk chunk = similarChunks.get(i);
                    contextBuilder.append("chunk ").append(i+1).append(" : ").append(chunk.getContent()).append("\n\n");
                    citedChunkIds.add(chunk.getId());
                }

                String context = contextBuilder.toString();
                // Format the prompt with context and query
                String prompt = String.format(PROMPT_TEMPLATE, context, query);

                //get answer from language model
                answer =chatLanguageModel.generate(prompt);

                citationText = similarChunks.stream()
                        .map(chunk -> "Document: " + chunk.getDocument().getTitle() + " (Chunk " + chunk.getChunkIndex()
                                + ")")
                        .collect(Collectors.joining("\n"));
            }
            successful=true;
            log.info("query processed successfully, {}" , query);
        } catch (Exception e) {
            log.error("error processing query");
            answer = "An error occurred while processing your query.";
            errorMessage = e.getMessage();
            successful = false;
        }

        long endTime = System.currentTimeMillis();
        long processingTime = endTime-startTime;

        QueryLog queryLog = QueryLog.builder()
                .query(query)
                .answer(answer)
                .citationText(citationText)
                .citedChunkIds(citedChunkIds)
                .timestamp(LocalDateTime.now())
                .processingTimeMs(processingTime)
                .successful(successful)
                .errorMessage(errorMessage)
                .modelUsed("gpt-4o-mini")
                .build();


        queryLogRepository.save(queryLog);
        return new QueryResult(query, answer, citationText, processingTime);
    }

    private float[] generateQueryEmbeddings(String query) {
        // Generate embeddings using OpenAI text-embedding-3-small model, same as used for doc
        try {
            Embedding embedding = embeddingModel.embed(query).content();
            float[] embeddingArray = new float[embedding.vector().length];

            for(int i=0; i<embedding.vector().length; i++){
                embeddingArray[i] = embedding.vector()[i];
            }
            return embeddingArray;
        } catch (Exception e) {
            log.error("error generating embeddings for query");
            throw new RuntimeException("failed to generate embeddings for query", e);
        }
    }

    public String toPgVectorString(float[] embedding) {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        for (int i = 0; i < embedding.length; i++) {
            sb.append(String.format("%.6f", embedding[i]));
            if (i < embedding.length - 1) {
                sb.append(", ");
            }
        }
        sb.append(']');
        return sb.toString();
    }

}
