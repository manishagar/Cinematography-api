package com.cinematography.adminapi.cinematography.service;
import java.security.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Component
public class TotpCrypto {
 private final SecureRandom random=new SecureRandom();
 @Value("${app.mfa.encryption-key:}") private String key;
 public byte[] secret(){byte[] b=new byte[20];random.nextBytes(b);return b;}
 public String randomToken(){byte[] b=new byte[32];random.nextBytes(b);return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
 public String base32(byte[] bytes){String alphabet="ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";StringBuilder out=new StringBuilder();int buffer=0,bits=0;for(byte b:bytes){buffer=(buffer<<8)|(b&255);bits+=8;while(bits>=5){bits-=5;out.append(alphabet.charAt((buffer>>bits)&31));}}if(bits>0)out.append(alphabet.charAt((buffer<<(5-bits))&31));return out.toString();}
 private SecretKeySpec aes(){byte[] b=Base64.getDecoder().decode(key);if(b.length!=32)throw new IllegalStateException("MFA key must be 32 bytes");return new SecretKeySpec(b,"AES");}
 public String encrypt(long user,byte[] secret){try{byte[] iv=new byte[12];random.nextBytes(iv);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,aes(),new GCMParameterSpec(128,iv));c.updateAAD(ByteBuffer.allocate(8).putLong(user).array());byte[] encrypted=c.doFinal(secret);return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length+encrypted.length).put(iv).put(encrypted).array());}catch(GeneralSecurityException e){throw new IllegalStateException(e);}}
 public byte[] decrypt(long user,String value){try{byte[] b=Base64.getDecoder().decode(value);Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,aes(),new GCMParameterSpec(128,Arrays.copyOf(b,12)));c.updateAAD(ByteBuffer.allocate(8).putLong(user).array());return c.doFinal(Arrays.copyOfRange(b,12,b.length));}catch(GeneralSecurityException e){throw new IllegalStateException(e);}}
 public long verify(byte[] secret,String code,long epochSeconds,long lastStep){if(code==null||!code.matches("[0-9]{6}"))return -1;long step=epochSeconds/30;for(long s=step-1;s<=step+1;s++){if(s<=lastStep)continue;try{Mac mac=Mac.getInstance("HmacSHA1");mac.init(new SecretKeySpec(secret,"HmacSHA1"));byte[] h=mac.doFinal(ByteBuffer.allocate(8).putLong(s).array());int o=h[h.length-1]&15;int n=(ByteBuffer.wrap(h,o,4).getInt()&0x7fffffff)%1000000;String expected=String.format(Locale.ROOT,"%06d",n);if(MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),code.getBytes(StandardCharsets.US_ASCII)))return s;}catch(GeneralSecurityException e){throw new IllegalStateException(e);}}return -1;}
}
