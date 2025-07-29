package com.ai.RAGify.repository;

import com.ai.RAGify.model.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    /*
    This query performs manual Euclidean distance calculation between:
    The stored embedding (embedding) from each row
    The input embedding (passed as :embedding)
    Steps:
    It unnests both arrays (embedding column and input :embedding) into rows.
    It matches the vectors by index using WITH ORDINALITY.
    It calculates Euclidean distance using:
    Orders the result by ascending distance.
    Returns top :limit rows.

    */
    @Query(value = "SELECT * FROM document_chunk " +
            "WHERE embedding IS NOT NULL " +
            "ORDER BY (SELECT SUM((e1.value - e2.value)^2) " +
            "          FROM UNNEST(embedding) WITH ORDINALITY AS e1(value, idx), " +
            "               UNNEST(CAST(:embedding AS float8[])) WITH ORDINALITY AS e2(value, idx) " +
            "          WHERE e1.idx = e2.idx) " +
            "LIMIT :limit", nativeQuery = true)
    List<DocumentChunk> findSimilarChunks(@Param("embedding") float[] embedding, @Param("limit") int limit);


    //But we can also use pgvector query
    /*@Query(value = """
        SELECT *, embedding <#> CAST(:embedding AS vector) AS similarity
        FROM document_chunk
        WHERE embedding IS NOT NULL
        ORDER BY similarity
        LIMIT :limit
        """, nativeQuery = true)
    List<DocumentChunk> findSimilarChunks(@Param("embedding") String pgVectorString, @Param("limit") int limit);
    */


    void deleteByDocumentId(Long documentId);
}
