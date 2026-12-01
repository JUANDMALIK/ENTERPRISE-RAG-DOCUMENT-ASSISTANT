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
