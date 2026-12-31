package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.IpAccessPolicyService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.net.InetAddress;
@RestController
public class InternalIpDecisionController {
 private final IpAccessPolicyService policy;
 public InternalIpDecisionController(IpAccessPolicyService policy){this.policy=policy;}
 @Value("${microservice.security.ip.internal-key:}") private String key;
 @PostMapping("/internal/ip/decision")
 public ResponseEntity<Void> decide(@RequestHeader(value="X-IP-Key",required=false) String supplied,@RequestHeader(value="X-Decision-IP",required=false) String ip) throws Exception {
  if(key.length()<32 || supplied==null || !MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8))) return ResponseEntity.status(403).build();
  if(ip==null || ip.length()>45 || !ip.matches("[0-9a-fA-F:.]+") || (!ip.contains(":") && !ip.matches("[0-9]+(\\.[0-9]+){3}"))) return ResponseEntity.badRequest().build();
  byte[] address;
  try { address=InetAddress.getByName(ip).getAddress(); } catch (java.net.UnknownHostException ex) { return ResponseEntity.badRequest().build(); }
  return ResponseEntity.status(policy.allowed(address)?204:403).build();
 }
}
