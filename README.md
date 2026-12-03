# Nexus AI - RAG Document Assistant

AI-powered document question answering system using Retrieval-Augmented Generation (RAG).

## Features
- PDF upload and text extraction
- Text chunking and embeddings
- Semantic retrieval using pgvector
- Gemini-powered document question answering
- Source tracking
- React chat interface

## Stack
- Java, Spring Boot 3.5.15, Spring AI 1.1.8
- Google Gemini
- PostgreSQL 18, pgvector
- React, Vite

## Architecture
User -> React -> Spring Boot -> PDF Processing -> Chunking -> Embeddings -> PostgreSQL/pgvector
Question -> Semantic Retrieval -> Relevant Chunks -> Gemini -> Answer with Sources

## Run Backend
Set GEMINI_API_KEY and DB_PASSWORD environment variables, then run:
.\mvnw.cmd -Pgemini spring-boot:run

## Run Frontend
cd frontend
npm install
npm run dev

## Objective
Provide document-grounded answers to questions about uploaded PDF files.

## Document retrieval API

Search indexed document chunks with `GET /api/documents/search?query=leave%20policy&topK=5`.
The result includes chunk content, source document metadata, chunk index, and
similarity score. `topK` defaults to 5 and must be between 1 and 100.

`POST /api/chat` retrieves chunks from pgvector using the configured
`app.rag.retrieval.top-k` and `app.rag.retrieval.similarity-threshold`, then
returns a grounded answer with source references:

```json
{
  "answer": "The policy provides 20 days of annual leave. [1]",
  "sources": [
    {
      "documentId": "42",
      "documentName": "leave-policy.pdf",
      "chunkIndex": 2
    }
  ]
}
```

The model's JSON answer is converted into the `StructuredChatAnswer` record;
invalid or empty structured output produces an explicit backend error. Run
focused backend tests with `.\mvnw.cmd "-Dtest=ChatServiceTest,ChatControllerTest" test`.
Set `--logging.level.com.axelor.ragassistant.chat=DEBUG` when starting the app
to log retrieval and citation counts without logging document content or
questions. Configure PostgreSQL, pgvector, and the selected embedding provider
before uploading or searching documents.
