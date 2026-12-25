package com.cinematography.adminapi.cinematography.service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Service;
import com.cinematography.cust.service.EncryptionService;
@Service
public class PasswordCredentialService {
 private final Argon2PasswordEncoder encoder = new Argon2PasswordEncoder(16,32,1,19456,2);
 @Value("${microservice.security.salt}") private String salt;
 public boolean matches(String raw,String stored,String algorithm){
  if(raw==null || stored==null || raw.length()>1024) return false;
  if("ARGON2ID".equals(algorithm)) return encoder.matches(raw,stored);
  if(!"LEGACY_PBKDF2".equals(algorithm)) return false;
  return MessageDigest.isEqual(EncryptionService.encrypt(raw,salt).getBytes(StandardCharsets.UTF_8),stored.getBytes(StandardCharsets.UTF_8));
 }
 public String encode(String raw){return encoder.encode(raw);}
}
