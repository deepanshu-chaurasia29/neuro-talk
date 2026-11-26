package com.neurotalk.backend.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.neurotalk.backend.common.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class GeminiAiProvider implements AiProvider {
    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final HttpClient httpClient;
    private final Duration timeout;

    public GeminiAiProvider(
            @Value("${neurotalk.ai.gemini-api-key:}") String apiKey,
            @Value("${neurotalk.ai.gemini-model:gemini-3.8-flash}") String model,
            @Value("${neurotalk.ai.gemini-base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${neurotalk.ai.timeout-seconds:60}") long timeoutSeconds) {
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.timeout = Duration.ofSeconds(timeoutSeconds);
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public boolean isConfigured() { return apiKey != null && !apiKey.isBlank(); }

    @Override
    public List<String> generateQuestions(String resumeText, int questionCount) {
        String prompt = "You are an interview coach. Create " + questionCount + " realistic interview questions "
                + "grounded only in the candidate resume below. Cover projects, skills, decisions, challenges, and personal contribution. "
                + "Do not invent experience. Avoid generic questions where a resume detail can be used. "
                + "Return only JSON in this exact shape: {\"questions\":[\"question text\"]}.\n\nRESUME:\n" + limit(resumeText, 14000);
        JsonObject output = call(prompt);
        JsonArray array = output.has("questions") && output.get("questions").isJsonArray()
                ? output.getAsJsonArray("questions") : new JsonArray();
        List<String> questions = new ArrayList<>();
        array.forEach(item -> {
            if (item.isJsonPrimitive() && item.getAsJsonPrimitive().isString()) {
                String question = item.getAsString().trim();
                if (!question.isBlank()) questions.add(question);
            }
        });
        if (questions.isEmpty()) throw DomainException.badGateway("AI_INVALID_RESPONSE", "The AI provider returned no interview questions. Please try again.");
        return questions.subList(0, Math.min(questionCount, questions.size()));
    }

    @Override
    public EvaluationData evaluateAnswer(String question, String resumeText, String transcript) {
        String prompt = "You are a fair interview practice evaluator. Evaluate only the answer to the interview question. "
                + "Do not infer personality, confidence, honesty, or employability. Score answer content only. "
                + "Use integer scores from 1 to 5 for relevance, clarity, completeness, evidence, and an overall score from 0 to 10. "
                + "Give specific, respectful feedback. Return only valid JSON with this shape: "
                + "{\"score\":7,\"criteria\":{\"relevance\":4,\"clarity\":4,\"completeness\":3,\"evidence\":3},"
                + "\"strengths\":[\"...\"],\"improvements\":[\"...\"],\"suggestions\":[\"...\"]}.\n\n"
                + "RESUME CONTEXT:\n" + limit(resumeText, 5000)
                + "\n\nQUESTION:\n" + limit(question, 2000)
                + "\n\nCANDIDATE ANSWER TRANSCRIPT:\n" + limit(transcript, 8000);
        JsonObject json = call(prompt);
        int score = clamp(readInt(json, "score", 5), 0, 10);
        JsonObject criteriaJson = json.has("criteria") && json.get("criteria").isJsonObject()
                ? json.getAsJsonObject("criteria") : new JsonObject();
        Map<String, Integer> criteria = new LinkedHashMap<>();
        for (String key : List.of("relevance", "clarity", "completeness", "evidence")) {
            criteria.put(key, clamp(readInt(criteriaJson, key, 3), 1, 5));
        }
        return new EvaluationData(score, criteria, readStringList(json, "strengths"),
                readStringList(json, "improvements"), readStringList(json, "suggestions"));
    }

    private JsonObject call(String prompt) {
        if (!isConfigured()) throw DomainException.badGateway("AI_NOT_CONFIGURED", "Gemini is selected but GEMINI_API_KEY is missing.");
        try {
            JsonObject body = new JsonObject();
            JsonArray contents = new JsonArray();
            JsonObject content = new JsonObject();
            JsonArray parts = new JsonArray();
            JsonObject part = new JsonObject();
            part.addProperty("text", prompt);
            parts.add(part);
            content.add("parts", parts);
            contents.add(content);
            body.add("contents", contents);
            JsonObject generationConfig = new JsonObject();
            generationConfig.addProperty("temperature", 0.25);
            generationConfig.addProperty("responseMimeType", "application/json");
            generationConfig.addProperty("maxOutputTokens", 2500);
            body.add("generationConfig", generationConfig);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/models/" + model + ":generateContent"))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw DomainException.badGateway("AI_PROVIDER_ERROR", "Gemini request failed (HTTP " + response.statusCode() + "). Check the API key and configured model.");
            }
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            String generatedText = root.getAsJsonArray("candidates").get(0).getAsJsonObject()
                    .getAsJsonObject("content").getAsJsonArray("parts").get(0).getAsJsonObject().get("text").getAsString();
            return JsonParser.parseString(stripMarkdownFence(generatedText)).getAsJsonObject();
        } catch (DomainException exception) {
            throw exception;
        } catch (Exception exception) {
            throw DomainException.badGateway("AI_PROVIDER_UNAVAILABLE", "Could not get a valid response from Gemini. Check your network, model name, and API key.");
        }
    }

    private String stripMarkdownFence(String value) {
        String text = value == null ? "" : value.trim();
        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "");
        }
        return text;
    }

    private String limit(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max);
    }

    private int readInt(JsonObject object, String key, int fallback) {
        try { return object.has(key) ? object.get(key).getAsInt() : fallback; }
        catch (RuntimeException ignored) { return fallback; }
    }

    private List<String> readStringList(JsonObject object, String key) {
        List<String> values = new ArrayList<>();
        if (object.has(key) && object.get(key).isJsonArray()) {
            object.getAsJsonArray(key).forEach(item -> {
                if (item.isJsonPrimitive()) {
                    String value = item.getAsString().trim();
                    if (!value.isBlank()) values.add(value);
                }
            });
        }
        return values;
    }

    private int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    @Override
    public String providerName() { return "gemini"; }
}
