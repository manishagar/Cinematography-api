package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;import org.springframework.jdbc.core.JdbcTemplate;import java.util.*;
@Service public class IpAccessPolicyService {
 private final JdbcTemplate db;private final AuthenticationPolicyService policies;
 public IpAccessPolicyService(JdbcTemplate db,AuthenticationPolicyService policies){this.db=db;this.policies=policies;}
 public static boolean matches(byte[] ip,byte[] network,int prefix){if(ip==null||network==null||ip.length!=network.length||(ip.length!=4&&ip.length!=16)||prefix<0||prefix>ip.length*8)return false;for(int i=0;i<prefix;i++){int mask=1<<(7-i%8);if((ip[i/8]&mask)!=(network[i/8]&mask))return false;}return true;}
 public boolean allowed(byte[] ip){var p=policies.current();if(!Boolean.TRUE.equals(p.getIpAccessEnabled()))return true;return evaluate(ip);}
 public boolean evaluate(byte[] ip){return diagnose(ip).allowedByRules();}
 public record Decision(boolean allowedByRules,String mode,boolean policyEnabled,String reason,int matchingAllowRules,int matchingBlockRules){}
 public Decision diagnose(byte[] ip){
  var p=policies.current(); String mode=String.valueOf(p.getIpAccessMode()); boolean enabled=Boolean.TRUE.equals(p.getIpAccessEnabled());
  if(ip==null||(ip.length!=4&&ip.length!=16))return new Decision(false,mode,enabled,"INVALID_ADDRESS",0,0);
  var rules=db.query("SELECT rule_type,network_address,prefix_length FROM dbo.authentication_ip_rules WHERE settings_id=1 AND active=1 AND (starts_at IS NULL OR starts_at<=SYSUTCDATETIME()) AND (ends_at IS NULL OR ends_at>SYSUTCDATETIME()) AND ip_version=?",(r,i)->new Rule(r.getString(1),r.getBytes(2),r.getInt(3)),ip.length==4?4:6);
  int allows=0,blocks=0; for(var r:rules){if(matches(ip,r.network,r.prefix)){if("BLOCK".equals(r.type))blocks++;if("ALLOW".equals(r.type))allows++;}}
  return resolve(mode,enabled,allows,blocks);
 }
 static Decision resolve(String mode,boolean enabled,int allows,int blocks){
  boolean allowed=blocks==0 && ("BLOCK_LIST".equals(mode)||allows>0);
  String reason=blocks>0?"MATCHING_BLOCK_RULE":allows>0?"MATCHING_ALLOW_RULE":allowed?"BLOCK_LIST_DEFAULT_ALLOW":"NO_MATCHING_ALLOW_RULE";
  return new Decision(allowed,mode,enabled,reason,allows,blocks);
 }
 private record Rule(String type,byte[] network,int prefix){}
}
