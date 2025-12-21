package com.student.travel_planner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;


// Сервис геоинтеграции через внешние API:
// OpenRouteService: геокодинг и маршрутизация
// Overpass API: поиск POI (достопримечательностей) на OpenStreetMap

@Service
@RequiredArgsConstructor
public class GeoService {

    private static final Logger log = LoggerFactory.getLogger(GeoService.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ors.api.key:}")
    private String orsApiKey;

    @Value("${ors.api.base-url:https://api.openrouteservice.org}")
    private String orsBaseUrl;

    @Value("${overpass.api.url:https://overpass-api.de/api/interpreter}")
    private String overpassUrl;

    // OpenRouter (LLM) — используем как крайний случай для геокодинга.
    @Value("${openrouter.api.key:}")
    private String openRouterApiKey;

    @Value("${openrouter.api.url:https://openrouter.ai/api/v1/chat/completions}")
    private String openRouterApiUrl;

    @Value("${openrouter.model:alibaba/tongyi-deepresearch-30b-a3b:free}")
    private String openRouterModel;

    // Опциональные заголовки OpenRouter
    @Value("${openrouter.http-referer:}")
    private String openRouterHttpReferer;

    @Value("${openrouter.x-title:}")
    private String openRouterXTitle;

    public Optional<double[]> geocode(String query) {
        String q = (query == null) ? "" : query.trim();
        if (q.isBlank()) {
            return Optional.empty();
        }

        // 1) Пытаемся через OpenRouteService
        Optional<double[]> ors = geocodeViaOrs(q);
        if (ors.isPresent()) {
            log.debug("Geocode resolved via ORS for query='{}'", q);
            return ors;
        }

        // 2) Фолбэк через OpenStreetMap Nominatim (ключ не требуется)
        Optional<double[]> nominatim = geocodeViaNominatim(q);
        if (nominatim.isPresent()) {
            log.debug("Geocode resolved via Nominatim for query='{}'", q);
            return nominatim;
        }

        // 3) Последний шанс: строгий запрос к OpenRouter, чтобы вернуть координаты JSON-ом
        Optional<double[]> llm = geocodeViaOpenRouter(q);
        if (llm.isPresent()) {
            log.debug("Geocode resolved via OpenRouter for query='{}'", q);
        }
        return llm;
    }

    private Optional<double[]> geocodeViaOrs(String query) {
        if (orsApiKey == null || orsApiKey.isBlank()) {
            return Optional.empty();
        }

        try {
            String url = orsBaseUrl + "/geocode/search?text=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", orsApiKey);
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));

            ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(null, headers), String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                return Optional.empty();
            }
            JsonNode root = objectMapper.readTree(resp.getBody());
            JsonNode features = root.get("features");
            if (features == null || !features.isArray() || features.isEmpty()) {
                return Optional.empty();
            }
            JsonNode coords = features.get(0).path("geometry").path("coordinates");
            if (!coords.isArray() || coords.size() < 2) {
                return Optional.empty();
            }
            double lon = coords.get(0).asDouble();
            double lat = coords.get(1).asDouble();
            return Optional.of(new double[]{lat, lon});
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private Optional<double[]> geocodeViaNominatim(String query) {
        try {
            String url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q="
                    + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);

            HttpHeaders headers = new HttpHeaders();
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            headers.set(HttpHeaders.USER_AGENT, "TravelPlanner/1.0 (edu-project)");

            ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(null, headers), String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                return Optional.empty();
            }

            JsonNode arr = objectMapper.readTree(resp.getBody());
            if (arr == null || !arr.isArray() || arr.isEmpty()) {
                return Optional.empty();
            }

            JsonNode first = arr.get(0);
            if (first == null || first.get("lat") == null || first.get("lon") == null) {
                return Optional.empty();
            }

            double lat = first.get("lat").asDouble();
            double lon = first.get("lon").asDouble();
            return Optional.of(new double[]{lat, lon});
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * Фолбэк-геокодинг через OpenRouter (LLM).
     * Идея: когда обычный геокодинг не нашёл адрес, попросить модель вернуть координаты строго JSON-ом.
     */
    private Optional<double[]> geocodeViaOpenRouter(String query) {
        if (openRouterApiKey == null || openRouterApiKey.isBlank()) {
            return Optional.empty();
        }

        try {
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", openRouterModel);
            requestBody.put("messages", List.of(
                    Map.of(
                            "role", "system",
                            "content",
                            "Ты — сервис геокодинга. Твоя задача: по тексту места вернуть координаты. " +
                                    "Отвечай СТРОГО JSON-объектом без markdown/пояснений. " +
                                    "Если точно определить координаты нельзя — верни lat:null, lon:null."
                    ),
                    Map.of(
                            "role", "user",
                            "content",
                            "Найди координаты (широта/долгота) для места: '" + query + "'. " +
                                    "Верни строго JSON: {\"lat\": number|null, \"lon\": number|null}. " +
                                    "Никаких дополнительных полей."
                    )
            ));
            requestBody.put("temperature", 0);
            requestBody.put("max_tokens", 120);
            // если модель поддерживает response_format — это поможет получить строгий JSON
            requestBody.put("response_format", Map.of("type", "json_object"));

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

            ResponseEntity<String> resp = restTemplate.exchange(openRouterApiUrl, HttpMethod.POST, entity, String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                return Optional.empty();
            }

            String content = extractContentFromOpenRouterResponse(resp.getBody());
            if (content == null || content.isBlank()) {
                return Optional.empty();
            }

            String cleaned = content
                    .replace("```json", "")
                    .replace("```", "")
                    .trim();

            JsonNode node;
            try {
                node = objectMapper.readTree(cleaned);
            } catch (Exception parseEx) {
                // иногда модель может вернуть текст + JSON — попробуем вытащить объект
                String extracted = extractJsonObject(cleaned);
                node = objectMapper.readTree(extracted);
            }

            JsonNode latNode = firstNonNull(node, "lat", "latitude");
            JsonNode lonNode = firstNonNull(node, "lon", "lng", "longitude");
            if (latNode == null || lonNode == null || latNode.isNull() || lonNode.isNull()) {
                return Optional.empty();
            }

            double lat = latNode.asDouble(Double.NaN);
            double lon = lonNode.asDouble(Double.NaN);
            if (Double.isNaN(lat) || Double.isNaN(lon)) {
                return Optional.empty();
            }
            if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
                return Optional.empty();
            }

            return Optional.of(new double[]{lat, lon});
        } catch (Exception e) {
            log.debug("OpenRouter geocode fallback failed for query='{}': {}", query, e.toString());
            return Optional.empty();
        }
    }

    private String extractContentFromOpenRouterResponse(String responseBody) {
        try {
            JsonNode responseJson = objectMapper.readTree(responseBody);
            JsonNode contentNode = responseJson.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.isNull()) {
                return null;
            }
            return contentNode.asText();
        } catch (Exception e) {
            return null;
        }
    }

    private String extractJsonObject(String text) {
        if (text == null) return "";
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return text;
    }

    private JsonNode firstNonNull(JsonNode node, String... fieldNames) {
        if (node == null || fieldNames == null) return null;
        for (String f : fieldNames) {
            JsonNode v = node.get(f);
            if (v != null && !v.isMissingNode()) {
                return v;
            }
        }
        return null;
    }

    // Возвращает GeoJSON линии маршрута между двумя точками.

    public Optional<String> directionsGeoJson(double startLat, double startLon, double endLat, double endLon) {
        // ORS Directions: /v2/directions/foot-walking/geojson
        try {
            String url = orsBaseUrl + "/v2/directions/foot-walking/geojson";

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("coordinates", List.of(List.of(startLon, startLat), List.of(endLon, endLat)));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (orsApiKey != null && !orsApiKey.isBlank()) {
                headers.set("Authorization", orsApiKey);
            }

            ResponseEntity<String> resp = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
            if (!resp.getStatusCode().is2xxSuccessful()) {
                return Optional.empty();
            }
            return Optional.ofNullable(resp.getBody());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    // Возвращает список объектов с полями: name, lat, lon, tags.

    public List<Map<String, Object>> findPois(double lat, double lon, int radiusMeters, String amenityOrTourismTag) {
        try {
            String tag = (amenityOrTourismTag == null || amenityOrTourismTag.isBlank()) ? "tourism" : amenityOrTourismTag;
            // Overpass QL: искать узлы/пути/отношения с указанным ключом в радиусе.
            String query = "[out:json][timeout:25];(nwr[" + tag + "](around:" + radiusMeters + "," + lat + "," + lon + "););out center 30;";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.TEXT_PLAIN);
            ResponseEntity<String> resp = restTemplate.exchange(overpassUrl, HttpMethod.POST, new HttpEntity<>(query, headers), String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                return List.of();
            }

            JsonNode root = objectMapper.readTree(resp.getBody());
            JsonNode elements = root.get("elements");
            if (elements == null || !elements.isArray()) {
                return List.of();
            }

            List<Map<String, Object>> result = new ArrayList<>();
            for (JsonNode el : elements) {
                JsonNode tags = el.get("tags");
                String name = tags != null && tags.get("name") != null ? tags.get("name").asText() : "(без названия)";

                Double elLat = el.has("lat") ? el.get("lat").asDouble() : null;
                Double elLon = el.has("lon") ? el.get("lon").asDouble() : null;
                if (elLat == null || elLon == null) {
                    JsonNode center = el.get("center");
                    if (center != null && center.has("lat") && center.has("lon")) {
                        elLat = center.get("lat").asDouble();
                        elLon = center.get("lon").asDouble();
                    }
                }
                if (elLat == null || elLon == null) continue;

                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", name);
                item.put("lat", elLat);
                item.put("lon", elLon);
                item.put("tags", tags != null ? objectMapper.convertValue(tags, Map.class) : Map.of());
                result.add(item);

                if (result.size() >= 30) break;
            }
            return result;
        } catch (Exception e) {
            return List.of();
        }
    }
}
