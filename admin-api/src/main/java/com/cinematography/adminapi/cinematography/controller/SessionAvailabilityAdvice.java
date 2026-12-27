package com.cinematography.adminapi.cinematography.controller;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.dao.RecoverableDataAccessException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestControllerAdvice(assignableTypes = SessionController.class)
public class SessionAvailabilityAdvice {
    @ExceptionHandler({DataAccessResourceFailureException.class,
        TransientDataAccessException.class, RecoverableDataAccessException.class,
        CannotCreateTransactionException.class})
    public ResponseEntity<Map<String,Object>> unavailable(Exception ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .cacheControl(CacheControl.noStore())
            .body(Map.of("status", "error", "statusCode", 503,
                "messages", java.util.List.of("Session service temporarily unavailable.")));
    }
}
