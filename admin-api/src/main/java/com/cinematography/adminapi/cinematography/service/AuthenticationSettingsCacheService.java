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
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.transaction.support.TransactionSynchronizationManager;
@Service @RequiredArgsConstructor
public class AuthenticationSettingsCacheService {
    private final JdbcTemplate db;
    private final AuthenticationSettingsMapper mapper;
    private AuthenticationSettingsDetails cached;
    private AuthenticationSettingsDetails load() {
        var rows = db.query("SELECT * FROM dbo.authentication_settings WHERE settings_id=1", new BeanPropertyRowMapper<>(AuthenticationSettingsValue.class));
        if (rows.size()!=1) throw AuthenticationSettingsException.unavailable();
        return mapper.details(rows.getFirst());
    }
    public synchronized AuthenticationSettingsDetails current() {
        // Never publish data from an enclosing transaction, including uncommitted writes.
        if (TransactionSynchronizationManager.isActualTransactionActive()) return load();
        var version = db.queryForObject("SELECT settings_version FROM dbo.authentication_settings WHERE settings_id=1", Long.class);
        if (version==null) throw AuthenticationSettingsException.unavailable();
        if (cached==null || !version.equals(cached.getSettingsVersion())) cached=load();
        return mapper.copy(cached);
    }
    public synchronized void invalidate() { cached=null; }
}

