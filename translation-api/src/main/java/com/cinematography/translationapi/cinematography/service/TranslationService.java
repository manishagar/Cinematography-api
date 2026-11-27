package com.cinematography.translationapi.cinematography.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import java.util.*;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.cinematography.translationapi.cinematography.dtos.BatchTranslationRequest;
import com.cinematography.translationapi.cinematography.dtos.TranslationRequest;
import com.cinematography.translationapi.cinematography.dtos.TranslationResponse;
import com.cinematography.translationapi.cinematography.entities.TranslationValue;
import com.cinematography.translationapi.cinematography.repository.TranslationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TranslationService {

    private final TranslationRepository
            translationRepository;

    private final GoogleTranslationService
            googleTranslationService;

    private static final Map<String, String> LANGUAGES =
            Map.ofEntries(

                Map.entry("en", "English"),

                Map.entry("hi", "हिन्दी"),

                Map.entry("ta", "தமிழ்"),

                Map.entry("te", "తెలుగు"),

                Map.entry("mr", "मराठी"),

                Map.entry("gu", "ગુજરાતી"),

                Map.entry("bn", "বাংলা"),

                Map.entry("pa", "ਪੰਜਾਬੀ"),

                Map.entry("kn", "ಕನ್ನಡ"),

                Map.entry("ml", "മലയാളം"),

                Map.entry("ur", "اردو")
            );

    /*
     * Translate single text.
     */
    public TranslationResponse translate(
            TranslationRequest request) {

        return translateText(

            request.getText(),

            request.getSourceLanguage(),

            request.getTargetLanguage()
        );
    }

    /*
     * Common translation business logic.
     */
    public TranslationResponse translateText(

            String originalText,

            String sourceLanguage,

            String targetLanguage) {

        sourceLanguage =
            normalizeLanguage(sourceLanguage);

        targetLanguage =
            normalizeLanguage(targetLanguage);

        validateLanguage(sourceLanguage);

        validateLanguage(targetLanguage);

        validateText(originalText);

        /*
         * STEP 1:
         * Source and target languages are the same.
         */
        if (sourceLanguage.equals(targetLanguage)) {

            return new TranslationResponse(

                originalText,

                originalText,

                sourceLanguage,

                targetLanguage,

                "ORIGINAL"
            );
        }

        /*
         * STEP 2:
         * Generate SHA-256 hash.
         */
        String sourceHash =
                generateHash(originalText);

        /*
         * STEP 3:
         * Check translation in database.
         */
        Optional<TranslationValue> existingTranslation =
            translationRepository
                .findBySourceHashAndSourceLanguageAndTargetLanguage(

                    sourceHash,

                    sourceLanguage,

                    targetLanguage
                );

        /*
         * STEP 4:
         * If translation exists, return from DB.
         */
        if (existingTranslation.isPresent()) {

            log.info(
                "Translation retrieved from DB. Language: {}",
                targetLanguage
            );

            return buildResponse(
                existingTranslation.get(),
                "DATABASE"
            );
        }

        /*
         * STEP 5:
         * Translation does not exist.
         * Call Google Cloud Translation API.
         */
        String translatedText;

        try {

            log.info(
                "Calling Google Translation API. Language: {}",
                targetLanguage
            );

            translatedText =
                googleTranslationService.translate(

                    originalText,

                    sourceLanguage,

                    targetLanguage
                );

        } catch (
                RestClientException |
                IllegalStateException exception) {

            log.warn(
                "Google Translation API failed. Language: {}",
                targetLanguage
            );

            /*
             * Return original text if Google API fails.
             * Do not save failed translations.
             */
            return new TranslationResponse(

                originalText,

                originalText,

                sourceLanguage,

                targetLanguage,

                "FALLBACK"
            );
        }

        /*
         * STEP 6:
         * Prepare translation entity.
         */
        TranslationValue translationValue =
                new TranslationValue();

        translationValue.setOriginalText(
            originalText
        );

        translationValue.setSourceHash(
            sourceHash
        );

        translationValue.setSourceLanguage(
            sourceLanguage
        );

        translationValue.setTargetLanguage(
            targetLanguage
        );

        translationValue.setTranslatedText(
            translatedText
        );

        translationValue.setTranslationProvider(
            "GOOGLE"
        );

        /*
         * STEP 7:
         * Save translated content in database.
         */
        try {

            TranslationValue savedTranslation =
                translationRepository.saveAndFlush(
                    translationValue
                );

            log.info(
                "Translation saved successfully. ID: {}",
                savedTranslation.getTranslationId()
            );

            return buildResponse(

                savedTranslation,

                "EXTERNAL_API"
            );

        } catch (DataIntegrityViolationException exception) {

            /*
             * Handle concurrent requests.
             * Another request may have inserted
             * the same translation.
             */
            Optional<TranslationValue> savedTranslation =
                translationRepository
                    .findBySourceHashAndSourceLanguageAndTargetLanguage(

                        sourceHash,

                        sourceLanguage,

                        targetLanguage
                    );

            if (savedTranslation.isPresent()) {

                return buildResponse(

                    savedTranslation.get(),

                    "DATABASE"
                );
            }

            throw exception;
        }
    }

    /*
     * Translate multiple texts.
     */
    public List<TranslationResponse> translateBatch(
            BatchTranslationRequest request) {

        String sourceLanguage =
            normalizeLanguage(
                request.getSourceLanguage()
            );

        String targetLanguage =
            normalizeLanguage(
                request.getTargetLanguage()
            );

        validateLanguage(sourceLanguage);

        validateLanguage(targetLanguage);

        List<String> texts = request.getTexts();

        if (texts == null || texts.isEmpty()
                || texts.size() > 50) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Between 1 and 50 texts are required"
            );
        }

        texts.forEach(this::validateText);

        long totalCharacters = texts.stream()

            .mapToLong(String::length)

            .sum();

        if (totalCharacters > 20000) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Batch must not exceed 20000 characters"
            );
        }

        List<TranslationResponse> responses =
                new ArrayList<>();

        /*
         * Avoid translating duplicate values
         * within the same request.
         */
        Map<String, TranslationResponse> requestCache =
                new HashMap<>();

        for (String text : texts) {

            TranslationResponse response =
                requestCache.get(text);

            if (response == null) {

                response = translateText(

                    text,

                    sourceLanguage,

                    targetLanguage
                );

                requestCache.put(text, response);
            }

            responses.add(response);
        }

        return responses;
    }

    /*
     * Get supported languages.
     */
    public List<Map<String, String>> getLanguages() {

        return LANGUAGES.entrySet()

            .stream()

            .sorted(
                Map.Entry.comparingByKey()
            )

            .map(entry -> Map.of(

                "code", entry.getKey(),

                "name", entry.getValue()
            ))

            .toList();
    }

    /*
     * Prepare response.
     */
    private TranslationResponse buildResponse(

            TranslationValue value,

            String translationSource) {

        return new TranslationResponse(

            value.getOriginalText(),

            value.getTranslatedText(),

            value.getSourceLanguage(),

            value.getTargetLanguage(),

            translationSource
        );
    }

    /*
     * Validate original text.
     */
    private void validateText(String text) {

        if (text == null || text.isBlank()) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Text is required"
            );
        }

        if (text.length() > 5000) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Text must not exceed 5000 characters"
            );
        }
    }

    /*
     * Normalize language code.
     */
    private String normalizeLanguage(String language) {

        if (language == null || language.isBlank()) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Language is required"
            );
        }

        return language.trim()
                .toLowerCase(Locale.ROOT);
    }

    /*
     * Validate supported language.
     */
    private void validateLanguage(String language) {

        if (!LANGUAGES.containsKey(language)) {

            throw new ResponseStatusException(

                HttpStatus.BAD_REQUEST,

                "Unsupported language: " + language
            );
        }
    }

    /*
     * Generate SHA-256 hash.
     */
    private String generateHash(String text) {

        try {

            MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(

                text.getBytes(
                    StandardCharsets.UTF_8
                )
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(

                "Unable to generate source hash",

                exception
            );
        }
    }
}
