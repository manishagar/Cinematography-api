package com.cinematography.adminapi.cinematography.service;
import java.security.SecureRandom;import java.security.MessageDigest;import java.util.HexFormat;import java.nio.charset.StandardCharsets;import org.springframework.stereotype.Service;
@Service public class ReauthenticationTokenGenerator {
 private final SecureRandom random=new SecureRandom();
 public String generate(){byte[] b=new byte[32];random.nextBytes(b);return HexFormat.of().formatHex(b);}
 public String hash(String token){if(token==null||!token.matches("[0-9a-f]{64}"))throw new IllegalArgumentException();try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));}catch(java.security.GeneralSecurityException e){throw new IllegalStateException(e);}}
}
