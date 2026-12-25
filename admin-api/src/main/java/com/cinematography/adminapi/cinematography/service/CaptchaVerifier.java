package com.cinematography.adminapi.cinematography.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import java.util.Map;
@Service
public class CaptchaVerifier {
 private final RateLimitPolicyService policies;
 public CaptchaVerifier(RateLimitPolicyService policies){this.policies=policies;}
 @Value("${app.captcha.secret:}") private String secret;
 @Value("${app.captcha.hostname:localhost}") private String hostname;
 private RestClient client(){
  var factory=new org.springframework.http.client.SimpleClientHttpRequestFactory();
  factory.setConnectTimeout(3000);factory.setReadTimeout(5000);
  return RestClient.builder().requestFactory(factory).build();
 }
 public boolean verify(String token){
  if(!policies.captcha().enabled())return true;
  if(secret.isBlank()||token==null||token.isBlank()||token.length()>4096)return false;
  try{
   var form=new LinkedMultiValueMap<String,String>();form.add("secret",secret);form.add("response",token);
   var result=client().post().uri("https://challenges.cloudflare.com/turnstile/v0/siteverify").contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);
   return result!=null&&Boolean.TRUE.equals(result.get("success"))&&hostname.equals(result.get("hostname"))&&"login".equals(result.get("action"));
  }catch(RuntimeException e){return false;}
 }
}
