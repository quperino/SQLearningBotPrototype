package ru.quperino.services.implementations;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import ru.quperino.dto.SolutionCheckRequest;
import ru.quperino.dto.SolutionCheckResponse;
import ru.quperino.services.AIEvaluationService;

import java.util.HashMap;
import java.util.Map;

@Service
@Log4j2
public class OllamaEvaluationService implements AIEvaluationService {
    private WebClient webClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ollama.url}")
    private String apiUrl;

    @Value("${ollama.model:qwen3:4b}")
    private String modelName;

    @PostConstruct
    public void init() {
        this.webClient = WebClient.create();
        log.info("Ollama URL: {}, model: {}", apiUrl, modelName);
    }

    @Override
    public SolutionCheckResponse evaluate(SolutionCheckRequest request) {
        String prompt = buildPrompt(request.getTaskText(), request.getUserSolution());

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", modelName);
        requestBody.put("prompt", prompt);
        requestBody.put("stream", false);

        try {
            Map responseBody = webClient.post()
                    .uri(apiUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            String generatedText = (String) responseBody.get("response");
            log.debug("Ollama response: {}", generatedText);
            return parseGeneratedText(generatedText);
        } catch (Exception e) {
            log.error("Ошибка при обращении к Ollama", e);
            return new SolutionCheckResponse("invalid", "Не удалось проверить решение из-за технической ошибки.", "");
        }
    }

    private String buildPrompt(String taskText, String userSolution) {
        return String.format("""
                Ты — эксперт по SQL. Пользователь отправляет решение задачи.
                
                Задача: %s
                
                Решение пользователя: %s
                
                Оцени решение. Твой ответ должен быть строго в формате JSON с полями:
                {
                  "status": "valid" или "invalid",
                  "message": "краткое пояснение, почему решение правильное или неправильное",
                  "suggestions": "советы по улучшению (если есть), иначе пустая строка"
                }
                
                Не добавляй никакого другого текста, только JSON.
                """, taskText, userSolution);
    }

    private SolutionCheckResponse parseGeneratedText(String text) {
        try {
            Map<String, Object> json = objectMapper.readValue(text, Map.class);
            String status = (String) json.getOrDefault("status", "invalid");
            String message = (String) json.getOrDefault("message", "");
            String suggestions = (String) json.getOrDefault("suggestions", "");
            return new SolutionCheckResponse(status, message, suggestions);
        } catch (Exception e) {
            log.warn("Не удалось распарсить JSON, пробуем старый метод: {}", e.getMessage());
            String lower = text.toLowerCase();
            boolean isValid = lower.contains("valid") && !lower.contains("invalid");
            if (isValid) {
                String message = extractMessage(text);
                String suggestions = extractSuggestions(text);
                return new SolutionCheckResponse("valid", message, suggestions);
            } else {
                return new SolutionCheckResponse("invalid", text, "");
            }
        }
    }

    private String extractMessage(String text) {
        String[] lines = text.split("\n");
        return lines.length > 0 ? lines[0] : text;
    }

    private String extractSuggestions(String text) {
        String[] lines = text.split("\n");
        if (lines.length > 1) {
            return String.join(" ", java.util.Arrays.copyOfRange(lines, 1, lines.length));
        }
        return "";
    }
}
