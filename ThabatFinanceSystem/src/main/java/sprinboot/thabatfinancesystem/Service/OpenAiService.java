package sprinboot.thabatfinancesystem.Service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OpenAiService {

    private final OpenAiChatModel chatModel;

    // System prompt can be externalized to application.properties for easier changes
    private static final String SYSTEM_PROMPT = """
            You are an AI assistant for Thabat Finance System.
            Be concise, clear, and provide accurate financial insights when relevant.
            If the question is unrelated to finance, still respond politely and helpfully.
            Don't ask questions just answer directly and be little funny
            """;

    public String generate(String message) {
        Prompt prompt = new Prompt(
                new SystemMessage(SYSTEM_PROMPT),
                new UserMessage(message)
        );
        return chatModel.call(prompt).getResult().getOutput().getText();
    }
}
