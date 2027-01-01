package com.cinematography.adminapi.cinematography.controller;
import java.util.*;
import java.time.*;
import java.sql.Timestamp;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import com.cinematography.adminapi.cinematography.service.AuthenticationSettingsAccessService;
import com.cinematography.adminapi.cinematography.service.SessionPolicyService;
import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @Transactional
@RequestMapping("/admin/users/admin/operations/audit")
public class Phase6AuditController {
 private final JdbcTemplate db;
 private final AuthenticationSettingsAccessService access;
 private final SessionPolicyService policy;
 private static final ZoneId IST=ZoneId.of("Asia/Kolkata");
 private static final String COLS="audit_id,username,action,action_status,login_method,ip_address,created_at";
 private record Filter(String sql,Object[] args){}
 private Filter filter(String username,String status,String event,String from,String to){
  if(username.length()>50||status.length()>20||event.length()>40)throw bad();
  var sql=new StringBuilder(" FROM dbo.user_session_audit WHERE 1=1"); var args=new ArrayList<Object>();
  if(!username.isBlank()){sql.append(" AND username=?");args.add(username);}
  if(!status.isBlank()){sql.append(" AND action_status=?");args.add(status);}
  if(!event.isBlank()){sql.append(" AND action=?");args.add(event);}
  try {if(!from.isBlank()){sql.append(" AND created_at>=?");args.add(utc(LocalDate.parse(from)));}if(!to.isBlank()){sql.append(" AND created_at<?");args.add(utc(LocalDate.parse(to).plusDays(1)));}if(!from.isBlank()&&!to.isBlank()&&LocalDate.parse(from).isAfter(LocalDate.parse(to)))throw bad();}catch(DateTimeException e){throw bad();}
  return new Filter(sql.toString(),args.toArray());
 }
 private static Timestamp utc(LocalDate d){return Timestamp.valueOf(d.atStartOfDay(IST).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());}
 private static ResponseStatusException bad(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid audit filter");}
 private List<Map<String,Object>> rows(String sql,Object... args){var result=db.queryForList(sql,args);for(var r:result)for(var k:new ArrayList<>(r.keySet()))if(r.get(k) instanceof Timestamp t)r.put(k,t.toLocalDateTime().toInstant(ZoneOffset.UTC).toString());return result;}
 @GetMapping public Map<String,Object> list(@RequestHeader("Authorization") String bearer,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="") String username,@RequestParam(defaultValue="") String status,@RequestParam(defaultValue="") String event,@RequestParam(defaultValue="") String from,@RequestParam(defaultValue="") String to){access.read(bearer);if(page<0||page>100000)throw bad();var f=filter(username,status,event,from,to);var args=new ArrayList<>(Arrays.asList(f.args));args.add(page*25);return Map.of("items",rows("SELECT "+COLS+f.sql+" ORDER BY created_at DESC,audit_id DESC OFFSET ? ROWS FETCH NEXT 25 ROWS ONLY",args.toArray()),"total",db.queryForObject("SELECT COUNT_BIG(*)"+f.sql,Long.class,f.args));}
 @GetMapping("/{id}") public Map<String,Object> detail(@RequestHeader("Authorization") String bearer,@PathVariable long id){access.read(bearer);var r=rows("SELECT "+COLS+",user_agent,description,created_by FROM dbo.user_session_audit WHERE audit_id=?",id);if(r.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);return r.getFirst();}
 @GetMapping("/summary") public Map<String,Object> summary(@RequestHeader("Authorization") String bearer){access.read(bearer);var start=utc(LocalDate.now(IST).minusDays(6));return Map.of("events",rows("SELECT action,action_status,COUNT_BIG(*) total FROM dbo.user_session_audit WHERE created_at>=? GROUP BY action,action_status",start),"daily",rows("SELECT CONVERT(varchar(10),DATEADD(minute,330,created_at),23) day,COUNT_BIG(*) total FROM dbo.user_session_audit WHERE created_at>=? GROUP BY CONVERT(varchar(10),DATEADD(minute,330,created_at),23) ORDER BY day",start),"retentionDays",policy.current().retention());}
 @GetMapping("/sessions") public List<Map<String,Object>> sessions(@RequestHeader("Authorization") String bearer,@RequestParam String username){access.read(bearer);if(username.isBlank()||username.length()>50)throw bad();return rows("SELECT TOP (100) s.login_at,s.logout_at,s.login_method,s.ip_address,s.user_agent,s.session_status FROM dbo.user_sessions s JOIN dbo.users u ON u.user_id=s.user_id WHERE u.username=? ORDER BY s.login_at DESC",username);}
 @GetMapping("/incidents") public List<Map<String,Object>> incidents(@RequestHeader("Authorization") String bearer){access.read(bearer);return rows("SELECT TOP (200) "+COLS+",description FROM dbo.user_session_audit WHERE action_status='FAILED' OR action IN ('REFRESH_TOKEN_REUSE','SESSION_LIMIT_EXCEEDED') ORDER BY created_at DESC,audit_id DESC");}
 @GetMapping("/export") public ResponseEntity<String> export(@RequestHeader("Authorization") String bearer,@RequestParam(defaultValue="") String username,@RequestParam(defaultValue="") String status,@RequestParam(defaultValue="") String event,@RequestParam(defaultValue="") String from,@RequestParam(defaultValue="") String to){access.read(bearer);var f=filter(username,status,event,from,to);var r=rows("SELECT TOP (10001) "+COLS+f.sql+" ORDER BY created_at DESC,audit_id DESC",f.args);if(r.size()>10000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Narrow filters to at most 10000 records");var b=new StringBuilder(COLS+"\r\n");for(var row:r){var cells=new ArrayList<String>();for(String c:COLS.split(","))cells.add(csv(row.get(c)));b.append(String.join(",",cells)).append("\r\n");}return ResponseEntity.ok().header("Content-Disposition","attachment; filename=audit.csv").header("Cache-Control","no-store").contentType(MediaType.parseMediaType("text/csv;charset=UTF-8")).body(b.toString());}
 private static String csv(Object value){String s=Objects.toString(value,"");if(!s.isEmpty()&&("=+-@".indexOf(s.stripLeading().isEmpty()?' ':s.stripLeading().charAt(0))>=0||Character.isISOControl(s.charAt(0))))s="'"+s;return "\""+s.replace("\"","\"\"")+"\"";}

 @GetMapping("/report") public ResponseEntity<byte[]> report(@RequestHeader("Authorization") String bearer,@RequestParam String format,@RequestParam(defaultValue="") String username,@RequestParam(defaultValue="") String status,@RequestParam(defaultValue="") String event,@RequestParam(defaultValue="") String from,@RequestParam(defaultValue="") String to) throws java.io.IOException {
  access.read(bearer); if(!Set.of("xlsx","pdf").contains(format))throw bad();
  var f=filter(username,status,event,from,to); int limit=format.equals("pdf")?1000:10000;
  var r=rows("SELECT TOP ("+(limit+1)+") "+COLS+f.sql+" ORDER BY created_at DESC,audit_id DESC",f.args);
  if(r.size()>limit)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Narrow report filters");
  byte[] bytes=Phase6ReportWriter.write(format,COLS.split(","),r);
  return ResponseEntity.ok().header("Content-Disposition","attachment; filename=audit."+format).header("Cache-Control","no-store").contentType(MediaType.parseMediaType(format.equals("pdf")?"application/pdf":"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(bytes);
 }
 @GetMapping("/coverage") public List<Map<String,Object>> coverage(@RequestHeader("Authorization") String bearer){access.read(bearer);return rows("SELECT action,login_method,action_status,COUNT_BIG(*) total,MAX(created_at) last_seen_at FROM dbo.user_session_audit GROUP BY action,login_method,action_status ORDER BY action,login_method,action_status");}
 @GetMapping("/readiness") public Map<String,Object> readiness(@RequestHeader("Authorization") String bearer){access.read(bearer);return Map.of("auditTableReadable",true,"auditRecords",db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.user_session_audit",Long.class),"incidentRecords",db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.phase6_incident",Long.class),"retentionDays",policy.current().retention(),"regressionTesting","NOT_VERIFIED");}
 @GetMapping("/additional-report") public ResponseEntity<byte[]> additionalReport(@RequestHeader("Authorization") String bearer,@RequestParam String format,@RequestParam String kind,@RequestParam(defaultValue="") String username) throws java.io.IOException {
 access.read(bearer); if(!Set.of("xlsx","pdf").contains(format)||!Set.of("sessions","incidents").contains(kind)||username.length()>50)throw bad();
 int limit=format.equals("pdf")?1000:10000;
 String cols=kind.equals("sessions")?"u.username AS username,s.login_at,s.logout_at,s.login_method,s.session_status":"audit_id,case_status,priority,assigned_to";
 String sql=kind.equals("sessions")?" FROM dbo.user_sessions s JOIN dbo.users u ON u.user_id=s.user_id WHERE (?='' OR u.username=?) ORDER BY s.login_at DESC":" FROM dbo.phase6_incident ORDER BY audit_id DESC";
 var r=kind.equals("sessions")?rows("SELECT TOP ("+(limit+1)+") "+cols+sql,username,username):rows("SELECT TOP ("+(limit+1)+") "+cols+sql);
 if(r.size()>limit)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Report exceeds limit");
 return ResponseEntity.ok().header("Cache-Control","no-store").header("Content-Disposition","attachment; filename="+kind+"."+format).contentType(MediaType.parseMediaType(format.equals("pdf")?"application/pdf":"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(Phase6ReportWriter.write(format,cols.split(","),r));
 }
}
