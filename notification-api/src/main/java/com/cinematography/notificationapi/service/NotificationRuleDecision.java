package com.cinematography.notificationapi.service;
import java.util.*;
public final class NotificationRuleDecision {
 private NotificationRuleDecision(){}
 public record Condition(int priority,String domain,String decision){}
 public static Optional<String> decide(String event,String domain,List<Condition> conditions){
  if(!"LOGIN_SUCCESS".equals(event))return Optional.empty();
  return conditions.stream().sorted(Comparator.comparingInt(Condition::priority)).filter(c->c.domain().isEmpty()||c.domain().equalsIgnoreCase(domain)).map(Condition::decision).findFirst();
 }
}
