# Nexus AI — System Architecture

## Overall Architecture

`mermaid
flowchart TD
    A[User] --> B[React Frontend]
    B --> C[Spring Boot API]

    C --> D[PDF Processing]
    D --> E[Text Chunking]
    E --> F[Gemini Embeddings]
    F --> G[(PostgreSQL + pgvector)]

    B --> H[User Question]
    H --> C
    C --> I[Vector Similarity Retrieval]
    I --> G
    G --> J[Relevant Document Chunks]
    J --> K[Gemini AI]
    K --> L[Response + Sources]
    L --> B
