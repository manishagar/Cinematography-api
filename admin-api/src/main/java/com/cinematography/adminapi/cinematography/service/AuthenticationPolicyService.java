package com.cinematography.adminapi.cinematography.service;

import java.util.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import com.cinematography.adminapi.cinematography.dtos.*;
import com.cinematography.adminapi.cinematography.entities.*;
import com.cinematography.adminapi.cinematography.repository.*;
@Service @RequiredArgsConstructor
public class AuthenticationPolicyService {
    private final AuthenticationSettingsCacheService cache;
    public AuthenticationSettingsDetails current() { return cache.current(); }
    public AuthenticationSettingsDetails currentLocked() { return cache.currentLocked(); }
    // Internal policy access only. Existing authentication flows are not wired in Step 5.6.
}

