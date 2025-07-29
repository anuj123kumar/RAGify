package com.ai.RAGify.service;

import com.ai.RAGify.model.Document;
import com.ai.RAGify.model.DocumentChunk;
import com.ai.RAGify.repository.DocumentChunkRepository;
import com.ai.RAGify.repository.DocumentRepository;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.data.embedding.Embedding;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {
    public final DocumentRepository documentRepository;
    public final DocumentChunkRepository documentChunkRepository;
    public final EmbeddingModel embeddingModel;

    private static final int CHUNK_SIZE = 1000;
    private static final int CHUNK_OVERLAP = 250;

    @Transactional
    public Document uploadDocument(MultipartFile file, String title) {
        try {
            log.info("uploading is in process.....");
            Document.DocumentType documentType = determineDocumentType(file.getOriginalFilename());
            String content = extractContentFromDocument(file,documentType);
            Document document = Document.builder()
                    .title(title)
                    .documentType(documentType)
                    .fileName(file.getOriginalFilename())
                    .content(content)
                    .fileSize(file.getSize())
                    .processed(false)
                    .build();

            Document savedDocument = documentRepository.save(document);
            //ensure document is saved before processing
            documentRepository.flush();

            processDocumentAsync(savedDocument.getId());
            log.info("document uploaded successfully");
            return savedDocument;
        } catch (IOException e) {
            log.error("error uploading document", e);
            throw new RuntimeException("failed to upload document" + e.getMessage());
        }
    }


    private Document.DocumentType determineDocumentType(String fileName) {
        if (fileName == null) {
            return Document.DocumentType.TEXT;
        }

        String lowercaseFilename = fileName.toLowerCase();
        if (lowercaseFilename.endsWith(".pdf")) {
            return Document.DocumentType.PDF;
        } else if (lowercaseFilename.endsWith(".md")) {
            return Document.DocumentType.MARKDOWN;
        } else if (lowercaseFilename.endsWith(".csv")) {
            return Document.DocumentType.CSV;
        } else {
            return Document.DocumentType.TEXT;
        }
    }

    private String extractContentFromDocument(MultipartFile file, Document.DocumentType documentType) throws IOException{
        switch (documentType) {
            case PDF:
                try (PDDocument pdDocument = PDDocument.load(file.getInputStream())) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    return stripper.getText(pdDocument);
                }
            case CSV:
            case MARKDOWN:
            case TEXT:
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
                    return reader.lines().collect(Collectors.joining("\n"));
                }
            default:
                throw new IllegalArgumentException("Unsupported document type: " + documentType);
        }
    }

    @Async
    @Transactional
    private void processDocumentAsync(Long id) {
        try {
            Document document = documentRepository.findById(id).orElseThrow(()-> new RuntimeException("document not found with Id: "+ id));

            List<DocumentChunk> chunks = createDocumentIntoChunks(document);
            document.setChunkCount(chunks.size());

            //create embedding for each chunk
            for(DocumentChunk chunk: chunks){
                // Create embeddings using the OpenAI text-embedding-3-small model
                try {
                    //using langchain4j for embeddings
                    Embedding embedding = embeddingModel.embed(chunk.getContent()).content();
                    float[] embeddingArray = new float[embedding.vector().length];
                    for(int i=0; i<embedding.vector().length; i++){
                        embeddingArray[i]= (float) embedding.vector()[i];
                    }

                    chunk.setEmbedding(embeddingArray);
                    documentChunkRepository.save(chunk);
                } catch (Exception e) {
                    log.error("error creating embedding for chunk: {}" ,chunk.getId(), e);
                }
                document.setProcessed(true);
                documentRepository.save(document);
                log.info("document processed successfully: {}", document.getTitle());
            }
        } catch (Exception e) {
            log.error("error processing document with ID: {}", id, e);
            Document document = documentRepository.findById(id).orElse(null);
            if (document != null) {
                document.setProcessingError(e.getMessage());
                documentRepository.save(document);
            }
        }
    }

    private List<DocumentChunk> createDocumentIntoChunks(Document document) {
        String content = document.getContent();

        //splitting into chunks manually to avoid dependency issue
        List<String> chunks = new ArrayList<>();
        int length =content.length();
        for(int i=0; i<length; i+= CHUNK_SIZE-CHUNK_OVERLAP){
            int end = Math.min(i + CHUNK_SIZE, length);
            chunks.add(content.substring(i,end));
        }

        List<DocumentChunk> documentChunks = new ArrayList<>();
        for(int i=0; i< chunks.size(); i++){
            DocumentChunk chunk = DocumentChunk.builder()
                    .document(document)
                    .chunkIndex(i)
                    .content(chunks.get(i))
                    .metaData("source:" + document.getFileName())
                    .build();
            documentChunks.add(documentChunkRepository.save(chunk));
        }
        return documentChunks;
    }

    @Transactional(readOnly = true)
    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Document getDocumentById(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found with ID: " + id));
    }

    @Transactional
    public void deleteDocument(Long id) {
        documentChunkRepository.deleteByDocumentId(id);
        documentRepository.deleteById(id);
    }
}
