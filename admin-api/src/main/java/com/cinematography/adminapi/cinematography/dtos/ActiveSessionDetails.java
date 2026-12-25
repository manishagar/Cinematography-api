package com.cinematography.adminapi.cinematography.dtos;
public record ActiveSessionDetails(String sessionId,boolean current,String browser,String operatingSystem,String ipAddress,String loginMethod,long loginAt,long lastActivityAt,long idleExpiresAt,long expiresAt) {}
