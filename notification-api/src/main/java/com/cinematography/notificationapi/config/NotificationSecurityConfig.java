package com.cinematography.notificationapi.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
@Configuration
public class NotificationSecurityConfig {
 @Bean SecurityFilterChain notificationSecurity(HttpSecurity http,
    @Value("${app.notification.internal-key}") String key, @Value("${app.notification.management-key}") String managementKey) throws Exception {
  if (key.length() < 32 || managementKey.length() < 32 || key.equals(managementKey)) throw new IllegalStateException("Notification internal key must contain at least 32 characters");
  var filter = new OncePerRequestFilter() {
   @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
    String supplied=req.getHeader("X-Notification-Key");
    String management=req.getHeader("X-Notification-Management-Key");
    if(management!=null && MessageDigest.isEqual(managementKey.getBytes(StandardCharsets.UTF_8),management.getBytes(StandardCharsets.UTF_8))) {
     SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("management-service",null,List.of(new SimpleGrantedAuthority("ROLE_NOTIFICATION_MANAGEMENT"))));
    } else
    if(supplied!=null && MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8))) {
     SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("internal-service",null,List.of(new SimpleGrantedAuthority("ROLE_NOTIFICATION_INTERNAL"))));
    }
    chain.doFilter(req,res);
   }
  };
  return http.csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/actuator/health", "/actuator/info").permitAll().requestMatchers(org.springframework.http.HttpMethod.POST,"/internal/notifications/email","/internal/notifications/queue").hasRole("NOTIFICATION_INTERNAL").requestMatchers(org.springframework.http.HttpMethod.GET,"/internal/notifications/queue/{id}").access((authentication,context)->new org.springframework.security.authorization.AuthorizationDecision(authentication.get().getAuthorities().stream().anyMatch(authority->authority.getAuthority().equals("ROLE_NOTIFICATION_MANAGEMENT") || (authority.getAuthority().equals("ROLE_NOTIFICATION_INTERNAL") && context.getRequest().getRequestURI().matches("/internal/notifications/queue/[0-9a-fA-F-]{36}"))))).requestMatchers("/internal/notifications/**").hasRole("NOTIFICATION_MANAGEMENT").anyRequest().denyAll())
   .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.sendError(401)))
   .addFilterBefore(filter,UsernamePasswordAuthenticationFilter.class).build();
 }
}
