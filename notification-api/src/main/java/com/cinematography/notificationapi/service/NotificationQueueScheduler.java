package com.cinematography.notificationapi.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component
public class NotificationQueueScheduler {
 private final NotificationQueueWorker worker;
 @Value("${app.notification.queue-enabled:false}") private boolean enabled;
 @Value("${app.notification.queue-worker-enabled:false}") private boolean running;
 public NotificationQueueScheduler(NotificationQueueWorker worker){this.worker=worker;}
 @Scheduled(fixedDelayString="${app.notification.queue-poll-ms:5000}")
 public void poll(){if(enabled&&running)try{worker.process();}catch(RuntimeException ex){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Notification queue processing unavailable; check database and stuck jobs");}}
}
