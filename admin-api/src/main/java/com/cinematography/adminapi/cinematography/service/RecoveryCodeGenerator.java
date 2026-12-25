package com.cinematography.adminapi.cinematography.service;
import java.security.SecureRandom;import java.security.MessageDigest;import java.util.*;import java.nio.charset.StandardCharsets;import org.springframework.stereotype.Service;
@Service public class RecoveryCodeGenerator {
 private final SecureRandom random=new SecureRandom();
 public List<String> generate(int count){if(count<5||count>10)throw new IllegalArgumentException();Set<String> codes=new LinkedHashSet<>();while(codes.size()<count){byte[] b=new byte[16];random.nextBytes(b);codes.add(HexFormat.of().formatHex(b));}return List.copyOf(codes);}
 public String hash(String code){if(code==null||!code.matches("[0-9a-fA-F]{32}"))throw new IllegalArgumentException();try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII)));}catch(java.security.GeneralSecurityException e){throw new IllegalStateException(e);}}
}
