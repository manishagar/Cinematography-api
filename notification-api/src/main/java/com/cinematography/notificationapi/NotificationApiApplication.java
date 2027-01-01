package com.cinematography.notificationapi;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.scheduling.annotation.EnableAsync;
@SpringBootApplication
@EnableAsync
@org.springframework.scheduling.annotation.EnableScheduling
public class NotificationApiApplication {
    public static void main(String[] args) {
        new SpringApplicationBuilder(NotificationApiApplication.class)
            .properties("spring.config.name=notification-api").run(args);
    }
}
