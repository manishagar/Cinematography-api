package com.cinematography.gateway.service;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.time.Duration;
import jakarta.annotation.PostConstruct;
@Service
public class IpEnforcementService {
 @Value("${microservice.security.ip.enabled:false}") private boolean enabled;
 @Value("${microservice.security.ip.decision-url:https://localhost:8081/internal/ip/decision}") private String url;
 @Value("${microservice.security.ip.internal-key:}") private String key;
 private final WebClient client=WebClient.create();
 @PostConstruct void validate(){if(enabled && (key.length()<32 || !url.startsWith("https://")))throw new IllegalStateException("IP enforcement requires HTTPS and internal key");}
 // A malformed IP with a valid key must return 400; an invalid key must return 403.
 public Mono<String> connectivityProbe(String ip){
  if(key.length()<32 || !url.startsWith("https://")) return Mono.just("NOT_CONFIGURED");
  return probe("invalid",key).flatMap(valid -> probe("invalid","invalid").map(invalid -> valid==400 && invalid==403?"PASS":"FAIL")).onErrorReturn("FAIL");
 }
 private Mono<Integer> probe(String ip,String supplied){
  return client.post().uri(url).header("X-IP-Key",supplied).header("X-Decision-IP",ip)
   .exchangeToMono(r->r.releaseBody().thenReturn(r.statusCode().value())).timeout(Duration.ofSeconds(5));
 }
 public String signProbe(String ip,String status){
  if(key.length()<32)return "";
  try { String data=System.currentTimeMillis()+":"+status+":"+ip;
   var mac=javax.crypto.Mac.getInstance("HmacSHA256");
   mac.init(new javax.crypto.spec.SecretKeySpec(key.getBytes(java.nio.charset.StandardCharsets.UTF_8),"HmacSHA256"));
   return data+"|"+java.util.HexFormat.of().formatHex(mac.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  } catch(java.security.GeneralSecurityException e){return "";}
 }
 public Mono<Integer> decide(String ip){
  if(!enabled)return Mono.just(204);
  if(ip==null)return Mono.just(503);
  return client.post().uri(url).header("X-IP-Key",key).header("X-Decision-IP",ip).exchangeToMono(r->r.releaseBody().thenReturn(r.statusCode().value())).timeout(Duration.ofSeconds(5)).map(s->s==204?204:s==403?403:503).onErrorReturn(503);
 }
}
