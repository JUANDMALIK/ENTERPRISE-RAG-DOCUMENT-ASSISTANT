const fs = require("fs");
const path = require("path");

const root = process.cwd();
const chatDir = path.join(root, "src/main/java/com/axelor/ragassistant/chat");

function backup(file) {
    if (fs.existsSync(file)) {
        const backupFile = file + ".auto-backup";
        if (!fs.existsSync(backupFile)) {
            fs.copyFileSync(file, backupFile);
            console.log("Backup created:", path.basename(backupFile));
        }
    }
}

function writeFile(name, content) {
    const file = path.join(chatDir, name);
    backup(file);
    fs.writeFileSync(file, content.trimStart(), "utf8");
    console.log("Updated:", name);
}

if (!fs.existsSync(path.join(root, "pom.xml")) ||
    !fs.existsSync(chatDir)) {
    console.error("ERROR: Run this script from the project root.");
    process.exit(1);
}

const serviceFile = path.join(chatDir, "ChatService.java");
if (!fs.existsSync(serviceFile) ||
    !fs.readFileSync(serviceFile, "utf8").includes("chatWithContext")) {
    console.error("ERROR: Expected RAG ChatService implementation was not found.");
    console.error("No project files were changed.");
    process.exit(1);
}

writeFile("ChatResult.java", `
package com.axelor.ragassistant.chat;

import java.util.List;

public record ChatResult(String answer, List<SourceReference> sources) {
    public ChatResult {
        sources = sources == null ? List.of() : List.copyOf(sources);
    }
}
`);

writeFile("SourceReference.java", `
package com.axelor.ragassistant.chat;

public record SourceReference(
        String documentId,
        String documentName,
        Integer chunkIndex
) {
}
`);

writeFile("ChatController.java", `
package com.axelor.ragassistant.chat;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        ChatResult result = chatService.chatWithContext(request.message());

        // Compatibility fallback for older tests or mocked services.
        if (result == null) {
            return new ChatResponse(chatService.chat(request.message()), List.of());
        }

        return new ChatResponse(result.answer(), result.sources());
    }

    public record ChatRequest(@NotBlank String message) {
    }

    public record ChatResponse(
            String answer,
            List<SourceReference> sources
    ) {
    }
}
`);

console.log("\\nRAG chat response files created successfully.");
console.log("No existing document-ingestion files were changed.");
console.log("Next: run the backend tests before proceeding.");