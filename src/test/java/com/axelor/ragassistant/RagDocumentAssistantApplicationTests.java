package com.axelor.ragassistant;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
        classes = EnterpriseRagDocumentAssistantApplication.class,
        properties = {
        "spring.ai.model.chat=google-genai",
        "spring.ai.google.genai.api-key=test",
        "spring.ai.google.genai.embedding.api-key=test"
    }
)
class RagDocumentAssistantApplicationTests {

    @Test
    void contextLoads() {
    }
}
