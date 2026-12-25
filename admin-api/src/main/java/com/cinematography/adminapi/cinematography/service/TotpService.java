package com.cinematography.adminapi.cinematography.service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Service;
@Service public class TotpService {
 public String code(byte[] secret,long step){
  if(secret==null || secret.length<20 || step<0) throw new IllegalArgumentException();
  try {Mac mac=Mac.getInstance("HmacSHA1");mac.init(new SecretKeySpec(secret,"HmacSHA1"));byte[] h=mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());int o=h[h.length-1]&15;int v=ByteBuffer.wrap(h,o,4).getInt()&0x7fffffff;return String.format(java.util.Locale.ROOT,"%06d",v%1000000);}catch(java.security.GeneralSecurityException e){throw new IllegalStateException(e);}
 }
 public long verify(byte[] secret,String input,long epochSeconds,long lastStep){if(input==null||!input.matches("[0-9]{6}")||epochSeconds<30)return -1;long s=epochSeconds/30;for(long i=s-1;i<=s+1;i++){if(i>lastStep&&MessageDigest.isEqual(code(secret,i).getBytes(StandardCharsets.US_ASCII),input.getBytes(StandardCharsets.US_ASCII)))return i;}return -1;}
}
