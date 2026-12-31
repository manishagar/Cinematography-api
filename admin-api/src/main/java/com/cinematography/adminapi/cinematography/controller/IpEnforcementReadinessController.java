package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.*;
import com.cinematography.adminapi.cinematography.util.TrustedClientIpResolver;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.*;
import lombok.RequiredArgsConstructor;
import java.util.*;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/authentication/ip-enforcement-readiness")
public class IpEnforcementReadinessController {
 @org.springframework.beans.factory.annotation.Value("${microservice.security.ip.internal-key:}") private String key;
 private final AuthenticationSettingsAccessService access;
 private final IpAccessPolicyService policy;
 private final org.springframework.jdbc.core.JdbcTemplate db;
 private final TrustedClientIpResolver resolver;
 @GetMapping @Transactional(readOnly=true)
 public ResponseEntity<Map<String,Object>> readiness(@RequestHeader("Authorization") String bearer,jakarta.servlet.http.HttpServletRequest request) throws java.net.UnknownHostException {
  access.read(bearer);
  String ip=resolver.resolveClientIp(request);
  var decision=policy.diagnose(java.net.InetAddress.getByName(ip).getAddress());
  var checks = new LinkedHashMap<String,String>();
  checks.put("Current IP allowed by rules", decision.allowedByRules()?"PASS":"FAIL");
  checks.put("Recognized policy mode", Set.of("BLOCK_LIST","ALLOW_LIST").contains(decision.mode())?"PASS":"FAIL");
  checks.put("Gateway connectivity", probeStatus(request,ip));
  checks.put("Actual gateway enforcement", "NOT_VERIFIED");
  // Read-only prerequisites are not evidence of successful emergency recovery.
  var state = db.queryForList("SELECT settings_version, ip_access_enabled FROM dbo.authentication_settings WHERE settings_id=1");
  boolean single = state.size()==1;
  boolean consistent = single && state.getFirst().get("ip_access_enabled") instanceof Boolean enabled && enabled == decision.policyEnabled();
  checks.put("Recovery policy row", single ? "PASS" : "FAIL");
  checks.put("Recovery policy consistency", consistent ? "PASS" : "FAIL");
  checks.put("Emergency recovery", "NOT_VERIFIED");
  checks.put("Activation write guard", "LOCKED");
  String blocker = !decision.allowedByRules()?"Current IP would be blocked":
      "Gateway enforcement and emergency recovery not verified";
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("currentIp",ip,"currentIpAllowed",decision.allowedByRules(),"mode",decision.mode(),"policyEnabled",decision.policyEnabled(),"reason",decision.reason(),"readyForEnforcement",false,"blocker",blocker,"checks",checks,"settingsVersion",single ? Objects.toString(state.getFirst().get("settings_version"),"Unknown") : "Unknown"));
 }
 private String probeStatus(jakarta.servlet.http.HttpServletRequest request,String ip){
  String value=request.getHeader("X-IP-Probe");
  if(key.length()<32 || value==null || value.length()>256)return "NOT_VERIFIED";
  try {
   int split=value.lastIndexOf('|'); if(split<0)return "NOT_VERIFIED";
   String data=value.substring(0,split); String[] fields=data.split(":",3);
   if(fields.length!=3 || !ip.equals(fields[2]) || Math.abs(System.currentTimeMillis()-Long.parseLong(fields[0]))>30000)return "NOT_VERIFIED";
   var mac=javax.crypto.Mac.getInstance("HmacSHA256");
   mac.init(new javax.crypto.spec.SecretKeySpec(key.getBytes(java.nio.charset.StandardCharsets.UTF_8),"HmacSHA256"));
   if(!java.security.MessageDigest.isEqual(mac.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8)),java.util.HexFormat.of().parseHex(value.substring(split+1))))return "NOT_VERIFIED";
   return Set.of("PASS","FAIL","NOT_CONFIGURED").contains(fields[1])?fields[1]:"NOT_VERIFIED";
  } catch(Exception e){return "NOT_VERIFIED";}
 }
}
