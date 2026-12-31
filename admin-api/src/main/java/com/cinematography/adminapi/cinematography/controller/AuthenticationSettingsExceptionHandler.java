package com.cinematography.adminapi.cinematography.controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.cinematography.adminapi.cinematography.service.*;
import com.cinematography.adminapi.cinematography.dtos.*;
import jakarta.servlet.http.HttpServletRequest;
@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes={AuthenticationSettingsController.class,AuthenticationSettingsHistoryController.class,AuthenticationCapabilitiesController.class,EmergencySessionRevocationController.class,IpRuleReviewController.class})
public class AuthenticationSettingsExceptionHandler {
 private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AuthenticationSettingsExceptionHandler.class);
 public record ErrorBody(String status,int statusCode,java.util.List<String> messages){}
 private ResponseEntity<ErrorBody> error(HttpStatusCode status,String message){return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(new ErrorBody("ERROR",status.value(),java.util.List.of(message)));}
 @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
 public ResponseEntity<ErrorBody> status(org.springframework.web.server.ResponseStatusException ex){
  var s=ex.getStatusCode(); String message=switch(s.value()){case 400 -> ex instanceof AuthenticationSettingsException && ex.getReason()!=null && ex.getReason().matches("Invalid fields: [A-Za-z0-9_, ]+") ? ex.getReason() : "Invalid authentication configuration or request";case 401 -> "Invalid or expired session";case 403 -> "Access denied or reauthentication failed";case 404 -> "Requested user or configuration version not found";case 409 -> "Configuration conflict; reload current settings";case 429 -> "Reauthentication temporarily locked";case 503 -> "Authentication configuration unavailable or writes disabled";default -> "Request failed";};return error(s,message);
 }
 @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,org.springframework.web.bind.ServletRequestBindingException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
 public ResponseEntity<ErrorBody> invalid(Exception ex){return error(HttpStatus.BAD_REQUEST,"Invalid request format");}
 @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
 public ResponseEntity<ErrorBody> conflict(Exception ex){return error(HttpStatus.CONFLICT,"Configuration conflict; reload current settings");}
 @ExceptionHandler({org.springframework.dao.DataAccessException.class,org.springframework.transaction.TransactionException.class,com.cinematography.adminapi.exception.OtpAuthenticationException.class})
 public ResponseEntity<ErrorBody> unavailable(Exception ex){
  // Do not log request bodies, credentials, SQL parameter values or tokens.
  Throwable cause=ex;
  for(int i=0;i<20 && cause!=null;i++,cause=cause.getCause()) {
   if(cause instanceof java.sql.SQLException sql) {
    log.error("Authentication settings unavailable: exception={}, SQLState={}, vendorCode={}",ex.getClass().getName(),sql.getSQLState(),sql.getErrorCode());
    break;
   }
  }
  log.error("Authentication settings unavailable: exception={}, rootType={}",ex.getClass().getName(),org.springframework.core.NestedExceptionUtils.getMostSpecificCause(ex).getClass().getName());
  return error(HttpStatus.SERVICE_UNAVAILABLE,"Authentication configuration unavailable");
 }
}
