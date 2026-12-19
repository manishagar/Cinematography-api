package com.cinematography.adminapi.cinematography.dtos;
public record SessionTokenDetails(String token, String sessionId, long idleExpiresAt, long expiresAt) {}
