package com.cinematography.adminapi.cinematography.repository;

import com.cinematography.adminapi.cinematography.entities.AuthenticationSettingsValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import java.util.*;
import java.time.LocalDateTime;

public interface AuthenticationSettingsRepository extends JpaRepository<AuthenticationSettingsValue, Long> {

}
