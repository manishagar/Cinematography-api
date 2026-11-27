package com.cinematography.translationapi.cinematography.service;

import java.time.Duration;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class GoogleTranslationService {

    private final RestClient restClient;

    private final String translationUrl;

    private final String apiKey;

    public GoogleTranslationService(

        @Value("${translation.google.url}")
        String translationUrl,

        @Value("${translation.google.api-key}")
        String apiKey

    ) {

        this.translationUrl = translationUrl;

        this.apiKey = apiKey;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(
            Duration.ofSeconds(5)
        );

        factory.setReadTimeout(
            Duration.ofSeconds(10)
        );

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    public String translate(

            String originalText,

            String sourceLanguage,

            String targetLanguage) {

        Map<String, String> requestBody = Map.of(

            "q", originalText,

            "source", sourceLanguage,

            "target", targetLanguage,

            "format", "text"
        );

        JsonNode response = restClient

            .post()

            .uri(translationUrl)

            .header("X-Goog-Api-Key", apiKey)

            .contentType(MediaType.APPLICATION_JSON)

            .body(requestBody)

            .retrieve()

            .body(JsonNode.class);

        if (response == null) {

            throw new IllegalStateException(
                "Empty response from Google Translation API"
            );
        }

        JsonNode translatedText = response

            .path("data")

            .path("translations")

            .path(0)

            .path("translatedText");

        if (!translatedText.isTextual()
                || translatedText.asText().isBlank()) {

            throw new IllegalStateException(
                "Translated text is not available"
            );
        }

        return translatedText.asText();
    }
}
