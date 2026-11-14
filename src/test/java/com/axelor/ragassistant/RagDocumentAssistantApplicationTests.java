package com.axelor.ragassistant;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
        classes = EnterpriseRagDocumentAssistantApplication.class,
        properties = "spring.ai.openai.api-key=test"
)
class RagDocumentAssistantApplicationTests {

    @Test
    void contextLoads() {
    }
}