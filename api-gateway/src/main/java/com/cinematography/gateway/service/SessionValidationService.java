package com.cinematography.gateway.service;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;
import java.time.Duration;
import jakarta.annotation.PostConstruct;
@Service
public class SessionValidationService {
 @Value("${microservice.security.session.enabled:false}") boolean enabled;
 @Value("${microservice.security.session.validation-url:https://localhost:8081/internal/session/validate}") String url;
 @Value("${microservice.security.session.internal-key:}") String key;
 private final WebClient client=WebClient.create();
 @PostConstruct void check(){if(enabled && key.length()<32) throw new IllegalStateException("SESSION_INTERNAL_KEY must contain at least 32 characters");}
 public Mono<Boolean> validate(String bearer){
  if(!enabled)return Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Session validation required"));
  return client.post().uri(url).header("Authorization",bearer).header("X-Session-Key",key)
   .exchangeToMono(r->r.releaseBody().then(Mono.defer(()->{
    if(r.statusCode().is2xxSuccessful())return Mono.just(true);
    if(r.statusCode().value()==401)return Mono.just(false);
    return Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Session validation unavailable"));
   }))).timeout(Duration.ofSeconds(5)).onErrorMap(e->new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Session validation unavailable",e));
 }
}
