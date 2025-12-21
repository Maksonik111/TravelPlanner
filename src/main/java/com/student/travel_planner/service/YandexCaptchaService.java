package com.student.travel_planner.service;

import com.student.travel_planner.dto.YandexCaptchaResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
public class YandexCaptchaService {

    private final WebClient webClient;

    @Value("${yandex.captcha.secret-key}")
    private String secretKey;

    @Value("${yandex.captcha.validation-url}")
    private String verifyUrl;

    public YandexCaptchaService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public Mono<Boolean> verify(String token, String clientIp) {
        if (token == null || token.isEmpty()) {
            return Mono.just(false);
        }

        BodyInserters.FormInserter<String> body = BodyInserters.fromFormData("secret", secretKey)
                .with("token", token);

        if (clientIp != null && !clientIp.isEmpty()) {
            body = body.with("ip", clientIp);
        }

        return webClient.post()
                .uri(verifyUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .bodyToMono(YandexCaptchaResponse.class)
                .doOnNext(r -> System.err.println("[Captcha] verify response: status=" + r.getStatus() + ", message=" + r.getMessage()))
                .map(YandexCaptchaResponse::isSuccess)
                .onErrorResume(e -> {
                    System.err.println("[Captcha] error verifying Yandex Captcha: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                    return Mono.just(false);
                });
    }
}
