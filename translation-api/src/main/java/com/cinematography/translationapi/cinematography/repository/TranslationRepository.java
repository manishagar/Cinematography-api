package com.cinematography.translationapi.cinematography.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cinematography.translationapi.cinematography.entities.TranslationValue;

public interface TranslationRepository extends JpaRepository<TranslationValue, Long> {

    
    Optional<TranslationValue>
        findBySourceHashAndSourceLanguageAndTargetLanguage(

            String sourceHash,

            String sourceLanguage,

            String targetLanguage
        );
}
