package com.student.travel_planner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.student.travel_planner.dto.ai.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AIService {

    private static final Logger log = LoggerFactory.getLogger(AIService.class);

    @Value("${openrouter.api.key:}")
    private String openRouterApiKey;

    @Value("${openrouter.api.url:https://openrouter.ai/api/v1/chat/completions}")
    private String openRouterApiUrl;

    @Value("${openrouter.model:alibaba/tongyi-deepresearch-30b-a3b:free}")
    private String openRouterModel;

    // Заголовки для OpenRouter
    @Value("${openrouter.http-referer:}")
    private String openRouterHttpReferer;

    @Value("${openrouter.x-title:}")
    private String openRouterXTitle;

    private final RestTemplate restTemplate;
    private final GeoService geoService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Основной метод генерации
    public String generatePersonalizedRoute(TripPreferencesDto preferences) {
        try {
            if (openRouterApiKey == null || openRouterApiKey.isBlank()) {
                return "{\"error\":\"OpenRouter API key не задан (openrouter.api.key / OPENROUTER_API_KEY).\"}";
            }

            String location = preferences.location();

            Optional<double[]> geo = geoService.geocode(location);
            String coordText = geo.map(a -> String.format(Locale.ROOT, "координаты центра: %.6f, %.6f", a[0], a[1]))
                    .orElse("координаты не определены");

            String prompt = buildPlanPrompt(preferences, coordText);

            // Для плана просим JSON-объект
            int maxTokens = estimatePlanMaxTokens(preferences.days());

            String content = callOpenRouter(prompt, 0.35, maxTokens, "json_object");
            String extracted = extractJsonObject(content);

            // Если модель/лимит токенов всё равно дал обрезанный JSON — попробуем повторить с увеличенным лимитом.
            if (!isValidJsonObject(extracted)) {
                log.warn("ИИ вернул невалидный JSON (возможно, обрезан по токенам). days={}, maxTokens={}", preferences.days(), maxTokens);
                int retryTokens = Math.min(maxTokens + 1200, 8000);
                String content2 = callOpenRouter(prompt, 0.25, retryTokens, "json_object");
                extracted = extractJsonObject(content2);
            }

            return extracted;

        } catch (Exception e) {
            log.error("Ошибка при генерации маршрута через ИИ", e);
            return "{\"error\":\"Не удалось сгенерировать маршрут. Проверьте ключ OpenRouter/интернет и попробуйте позже.\"}";
        }
    }

    // Пытаемся распарсить ответ LLM как AiPlanDto
    public AiPlanParseResult tryParsePlan(String json) {
        if (json == null || json.isBlank()) {
            return new AiPlanParseResult(null, json, "Пустой ответ ИИ");
        }

        String extracted = extractJsonObject(json);
        String normalized = normalizePlanJson(extracted);

        // 1) сначала пробуем как есть
        try {
            AiPlanDto dto = objectMapper.readValue(normalized, AiPlanDto.class);
            return new AiPlanParseResult(dto, normalized, null);
        } catch (Exception ignored) {
            // Если JSON приходит как строка JSON внутри поля content
            // Попробуем прочитать как JsonNode и если распаковать
            try {
                JsonNode maybeNode = objectMapper.readTree(normalized);
                if (maybeNode.isTextual()) {
                    String inner = extractJsonObject(maybeNode.asText());
                    String innerNorm = normalizePlanJson(inner);
                    AiPlanDto dto = objectMapper.readValue(innerNorm, AiPlanDto.class);
                    return new AiPlanParseResult(dto, innerNorm, null);
                }
            } catch (Exception ignored2) {
            }

            // 2) иногда модель возвращает объект в нестандартном поле
            try {
                JsonNode root = objectMapper.readTree(normalized);
                JsonNode maybePlan = root;

                // некоторые модели могут завернуть план в поле data/result/plan
                for (String wrapper : List.of("plan", "data", "result")) {
                    JsonNode v = root.path(wrapper);
                    if (v != null && !v.isMissingNode() && !v.isNull() && v.isObject()) {
                        maybePlan = v;
                        break;
                    }
                }

                JsonNode dailyPlans = maybePlan.path("dailyPlans");
                if (dailyPlans.isTextual()) {
                    String arr = extractJsonArray(dailyPlans.asText());
                    var obj = (com.fasterxml.jackson.databind.node.ObjectNode) maybePlan.deepCopy();
                    obj.set("dailyPlans", objectMapper.readTree(arr));
                    maybePlan = obj;
                }

                AiPlanDto dto = objectMapper.treeToValue(maybePlan, AiPlanDto.class);
                String raw = objectMapper.writeValueAsString(maybePlan);
                return new AiPlanParseResult(dto, raw, null);
            } catch (Exception e) {
                return new AiPlanParseResult(null, extracted, "Не удалось распарсить JSON план");
            }
        }
    }

    // Рекомендации достопримечательностей
    public String getAttractionRecommendations(String location, String interests) {
        try {
            if (openRouterApiKey == null || openRouterApiKey.isBlank()) {
                return "{\"error\":\"OpenRouter API key не задан.\"}";
            }

            Optional<double[]> geo = geoService.geocode(location);
            String coordText = geo.map(a -> String.format(Locale.ROOT, "центр: %.6f, %.6f", a[0], a[1]))
                    .orElse("координаты не определены");

            String prompt = buildAttractionsPrompt(location, interests, coordText);

            // Для рекомендаций просим массив.
            String content = callOpenRouter(prompt, 0.2, 700, null);

            // нормализуем: array либо объект с полем-массивом
            return normalizeAttractionsToJsonArray(content);

        } catch (Exception e) {
            log.error("Ошибка при получении рекомендаций через ИИ", e);
            return "{\"error\":\"Не удалось получить рекомендации. Проверьте ключ OpenRouter/интернет и попробуйте позже.\"}";
        }
    }

    private String callOpenRouter(String userPrompt, double temperature, int maxTokens, String responseFormatType) {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", openRouterModel);
        requestBody.put("messages", List.of(
                Map.of(
                        "role", "system",
                        "content", "Ты — полезный сервис планирования путешествий. Отвечай ТОЛЬКО данными (без лишних рассуждений/markdown)."
                ),
                Map.of(
                        "role", "user",
                        "content", userPrompt
                )
        ));
        requestBody.put("temperature", temperature);
        requestBody.put("max_tokens", maxTokens);

        if (responseFormatType != null && !responseFormatType.isBlank()) {
            requestBody.put("response_format", Map.of("type", responseFormatType));
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(openRouterApiKey);

        // рекомендации OpenRouter
        if (openRouterHttpReferer != null && !openRouterHttpReferer.isBlank()) {
            headers.set("HTTP-Referer", openRouterHttpReferer);
        }
        if (openRouterXTitle != null && !openRouterXTitle.isBlank()) {
            headers.set("X-Title", openRouterXTitle);
        }

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        int maxAttempts = 3;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            ResponseEntity<String> response;
            try {
                response = restTemplate.exchange(openRouterApiUrl, HttpMethod.POST, entity, String.class);
            } catch (Exception e) {
                if (attempt < maxAttempts) {
                    sleepBackoff(attempt);
                    continue;
                }
                throw new IllegalStateException("Не удалось обратиться к OpenRouter.", e);
            }

            HttpStatusCode code = response.getStatusCode();

            if (code.is2xxSuccessful()) {
                return extractContentFromOpenRouterResponse(response.getBody());
            }

            // ретраи при лимитах/проблемах на стороне API
            if (attempt < maxAttempts && (code.value() == 429 || (code.value() >= 500 && code.value() <= 599))) {
                sleepBackoff(attempt);
                continue;
            }

            String body = response.getBody();
            throw new IllegalStateException("OpenRouter вернул статус " + code + (body == null ? "" : (": " + body)));
        }

        throw new IllegalStateException("Не удалось получить ответ от OpenRouter (исчерпаны попытки).");
    }

    private String extractContentFromOpenRouterResponse(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new IllegalStateException("Пустой ответ OpenRouter");
        }

        try {
            JsonNode responseJson = objectMapper.readTree(responseBody);

            // иногда OpenRouter может вернуть error-объект
            JsonNode error = responseJson.path("error");
            if (!error.isMissingNode() && !error.isNull()) {
                String msg = error.path("message").asText(null);
                if (msg != null && !msg.isBlank()) {
                    throw new IllegalStateException("OpenRouter error: " + msg);
                }
            }

            JsonNode contentNode = responseJson.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.isNull()) {
                throw new IllegalStateException("Неожиданный ответ OpenRouter: нет choices[0].message.content");
            }

            return contentNode.asText();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Не удалось распарсить JSON-ответ OpenRouter, верну тело как есть");
            return responseBody;
        }
    }

    private void sleepBackoff(int attempt) {
        long base = 500L * attempt;
        long jitter = ThreadLocalRandom.current().nextLong(0, 400);
        try {
            Thread.sleep(base + jitter);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private String buildPlanPrompt(TripPreferencesDto p, String coordText) {
        String interests = (p.interests() == null || p.interests().isEmpty())
                ? "без специальных интересов"
                : String.join(", ", p.interests());

        // Очень важно: просим строго JSON без markdown, иначе парсер будет страдать.
        return "Сгенерируй персонализированный маршрут путешествия.\n" +
                "\n" +
                "ОБЯЗАТЕЛЬНО: верни ответ СТРОГО как JSON-объект (без markdown/тройных кавычек/пояснений).\n" +
                "Схема JSON (все поля должны присутствовать):\n" +
                "{\n" +
                "  \"title\": string,\n" +
                "  \"description\": string,\n" +
                "  \"dailyPlans\": [\n" +
                "    {\n" +
                "      \"day\": int,\n" +
                "      \"morning\": [{\"name\":string,\"category\":string,\"description\":string,\"lat\":number|null,\"lon\":number|null,\"estimatedTime\":string|null,\"priceRange\":string|null}],\n" +
                "      \"afternoon\": [{...}],\n" +
                "      \"evening\": [{...}],\n" +
                "      \"notes\": string\n" +
                "    }\n" +
                "  ],\n" +
                "  \"estimatedBudget\": string,\n" +
                "  \"tips\": [string]\n" +
                "}\n" +
                "\n" +
                "Правила: \n" +
                "- Делай описания краткими (1–2 предложения).\n" +
                "- Учитывай темп (slow/normal/fast), бюджет (low/medium/high), предпочтения по еде, мобильность, детей.\n" +
                "- Не выдумывай координаты: если не уверен — ставь null.\n" +
                "- Делай рекомендации реалистичными для указанной локации.\n" +
                "\n" +
                "Входные данные:\n" +
                "Локация: " + safe(p.location()) + "\n" +
                "Дней: " + Math.max(p.days(), 1) + "\n" +
                "Интересы: " + interests + "\n" +
                "Темп: " + safe(p.travelPace()) + "\n" +
                "Бюджет: " + safe(p.budget()) + "\n" +
                "С детьми: " + safe(p.withKids()) + "\n" +
                "Еда: " + safe(p.foodPreferences()) + "\n" +
                "Мобильность: " + safe(p.mobility()) + "\n" +
                "Доп. текст: " + safe(p.freeText()) + "\n" +
                "Гео: " + coordText;
    }

    private String buildAttractionsPrompt(String location, String interests, String coordText) {
        String interestsSafe = interests == null ? "" : interests.trim();
        return "Порекомендуй 10–12 мест/достопримечательностей в локации: " + safe(location) + ".\n" +
                "Интересы: " + safe(interestsSafe) + ".\n" +
                "Гео: " + coordText + ".\n" +
                "\n" +
                "ОБЯЗАТЕЛЬНО: верни ответ СТРОГО как JSON МАССИВ объектов (только массив, без пояснений/markdown).\n" +
                "Каждый объект должен иметь поля: name, description, category, lat, lon, estimatedTime, priceRange.\n" +
                "Если координаты неизвестны — lat/lon = null.\n" +
                "description делай коротким (до 160 символов).";
    }

    // Нормализует наиболее частые вариации схемы JSON плана в ожидаемую AiPlanDto.
    private String normalizePlanJson(String json) {
        if (json == null || json.isBlank()) return json;

        try {
            JsonNode root = objectMapper.readTree(json);
            if (!root.isObject()) return json;

            // работаем только с верхним объектом
            var obj = (com.fasterxml.jackson.databind.node.ObjectNode) root;

            // dailyPlans aliases
            if (!obj.has("dailyPlans")) {
                for (String alias : List.of("daily_plans", "dailyPlan", "days", "dayPlans", "itinerary")) {
                    JsonNode v = obj.get(alias);
                    if (v != null && v.isArray()) {
                        obj.set("dailyPlans", v);
                        break;
                    }
                }
            }

            if (!obj.has("estimatedBudget")) {
                for (String alias : List.of("budget", "estimated_budget", "approxBudget")) {
                    JsonNode v = obj.get(alias);
                    if (v != null && (v.isTextual() || v.isNumber())) {
                        obj.put("estimatedBudget", v.asText());
                        break;
                    }
                }
            }

            if (!obj.has("tips")) {
                for (String alias : List.of("advice", "recommendations", "generalTips")) {
                    JsonNode v = obj.get(alias);
                    if (v != null && v.isArray()) {
                        obj.set("tips", v);
                        break;
                    }
                }
            }

            // нормализуем вложенные широта/долгота
            JsonNode dailyPlans = obj.get("dailyPlans");
            if (dailyPlans != null && dailyPlans.isArray()) {
                for (JsonNode dayNode : dailyPlans) {
                    if (!dayNode.isObject()) continue;
                    var dayObj = (com.fasterxml.jackson.databind.node.ObjectNode) dayNode;

                    for (String slot : List.of("morning", "afternoon", "evening")) {
                        JsonNode slotNode = dayObj.get(slot);
                        if (slotNode == null || !slotNode.isArray()) continue;
                        for (JsonNode a : slotNode) {
                            if (!a.isObject()) continue;
                            var ao = (com.fasterxml.jackson.databind.node.ObjectNode) a;

                            if (!ao.has("lat")) {
                                JsonNode lat = ao.get("latitude");
                                if (lat != null && lat.isNumber()) ao.set("lat", lat);
                            }
                            if (!ao.has("lon")) {
                                JsonNode lon = firstExisting(ao, "lon", "lng", "longitude");
                                if (lon != null && lon.isNumber()) ao.set("lon", lon);
                            }
                        }
                    }
                }
            }

            return objectMapper.writeValueAsString(obj);
        } catch (Exception ignored) {
            return json;
        }
    }

    private JsonNode firstExisting(com.fasterxml.jackson.databind.node.ObjectNode obj, String... fields) {
        if (obj == null) return null;
        for (String f : fields) {
            JsonNode v = obj.get(f);
            if (v != null && !v.isMissingNode() && !v.isNull()) return v;
        }
        return null;
    }

    private String normalizeAttractionsToJsonArray(String text) {
        if (text == null || text.isBlank()) {
            return "[]";
        }

        String cleaned = text
                .replace("```json", "")
                .replace("```", "")
                .trim();

        // 1) пробуем как JSON напрямую
        try {
            JsonNode node = objectMapper.readTree(cleaned);
            if (node.isArray()) {
                return objectMapper.writeValueAsString(node);
            }
            if (node.isObject()) {
                // некоторые модели заворачивают массив в объект
                for (String field : List.of("items", "attractions", "recommendations", "places", "results", "data")) {
                    JsonNode arr = node.path(field);
                    if (arr.isArray()) {
                        return objectMapper.writeValueAsString(arr);
                    }
                }
                // если это error-объект — вернём его как есть, контроллер покажет сообщение
                if (node.has("error")) {
                    return objectMapper.writeValueAsString(node);
                }
            }
        } catch (Exception ignored) {
        }

        // вытаскиваем подстроку с []
        String extracted = extractJsonArray(cleaned);

        // валидируем, что это массив
        try {
            JsonNode node = objectMapper.readTree(extracted);
            if (node.isArray()) {
                return objectMapper.writeValueAsString(node);
            }
        } catch (Exception ignored) {
        }

        // фолбэк: вернуть ошибку в JSON-формате
        String preview = cleaned.length() > 400 ? cleaned.substring(0, 400) + "..." : cleaned;
        return "{\"error\":\"ИИ вернул неожиданный формат рекомендаций.\",\"raw\":" + toJsonString(preview) + "}";
    }

    private String toJsonString(String s) {
        try {
            return objectMapper.writeValueAsString(s);
        } catch (Exception e) {
            return "\"\"";
        }
    }

    private List<String> splitInterests(String preferences) {
        if (preferences == null || preferences.isBlank()) return List.of();
        return Arrays.stream(preferences.split("[,;]"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .limit(10)
                .collect(Collectors.toList());
    }

    // Длинные планы (9+ дней) иначе обрезаются и превращаются в невалидный JSON.
    private int estimatePlanMaxTokens(int days) {
        int d = Math.max(days, 1);

        // База под заголовок/описание/советы
        int base = 900;

        // На каждый день план может содержать 6-15 активностей.
        // Берём достаточно большой запас.
        int perDay = 420;

        int estimated = base + perDay * d;

        // Практический диапазон: 1200..8000
        return Math.max(1200, Math.min(estimated, 8000));
    }

    private boolean isValidJsonObject(String text) {
        if (text == null || text.isBlank()) return false;
        try {
            JsonNode node = objectMapper.readTree(text);
            return node != null && node.isObject();
        } catch (Exception e) {
            return false;
        }
    }

    // Извлекает первый JSON-объект из произвольного текста, учитывая вложенность
    private String extractFirstBalancedJsonObject(String text) {
        if (text == null) return null;
        int start = text.indexOf('{');
        if (start < 0) return null;

        int depth = 0;
        boolean inString = false;
        boolean escaped = false;

        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);

            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }

            if (c == '"') {
                inString = true;
                continue;
            }

            if (c == '{') depth++;
            if (c == '}') {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }

        return null; // не нашли закрывающую скобку
    }

    // Извлекает первый JSON-массив [ ... ] из произвольного текста, учитывая вложенность
    private String extractFirstBalancedJsonArray(String text) {
        if (text == null) return null;
        int start = text.indexOf('[');
        if (start < 0) return null;

        int depth = 0;
        boolean inString = false;
        boolean escaped = false;

        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);

            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }

            if (c == '"') {
                inString = true;
                continue;
            }

            if (c == '[') depth++;
            if (c == ']') {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }

        return null;
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private String extractJsonObject(String text) {
        if (text == null) return "";

        // убираем возможные обёртки
        String cleaned = text
                .replace("```json", "")
                .replace("```", "")
                .trim();

        // Быстрый путь: если это уже похоже на JSON-объект
        if (cleaned.startsWith("{") && cleaned.endsWith("}")) {
            return cleaned;
        }

        // Иногда модели возвращают JSON-объект как строку.
        // Попробуем снять внешние кавычки и распарсить как JSON-строку.
        if ((cleaned.startsWith("\"") && cleaned.endsWith("\"")) || (cleaned.startsWith("'") && cleaned.endsWith("'"))) {
            String unquoted = cleaned.substring(1, cleaned.length() - 1);
            unquoted = unquoted.replace("\\\"", "\"");
            if (unquoted.contains("{") && unquoted.contains("}")) {
                cleaned = unquoted;
            }
        }

        // Надёжное извлечение первого корректно сбалансированного JSON-объекта по скобкам.
        String extracted = extractFirstBalancedJsonObject(cleaned);
        return extracted != null ? extracted : cleaned;
    }

    private String extractJsonArray(String text) {
        if (text == null) return "[]";

        String cleaned = text
                .replace("```json", "")
                .replace("```", "")
                .trim();

        // Быстрый путь
        if (cleaned.startsWith("[") && cleaned.endsWith("]")) {
            return cleaned;
        }

        String extracted = extractFirstBalancedJsonArray(cleaned);
        return extracted != null ? extracted : cleaned;
    }
}
