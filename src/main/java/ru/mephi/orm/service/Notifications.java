package ru.mephi.orm.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

@Component
public class Notifications {
    private final ApplicationEventPublisher events;

    public Notifications(ApplicationEventPublisher events) {
        this.events = events;
    }

    public void send(String recipient, String subject, String body) {
        events.publishEvent(new Message(recipient, subject, body));
    }

    public record Message(String recipient, String subject, String body) {
    }

    @Configuration
    @EnableAsync
    @ConditionalOnProperty(name = "app.mail.enabled", havingValue = "true")
    static class AsyncConfiguration {
        @Bean
        ThreadPoolTaskExecutor notificationExecutor() {
            var executor = new ThreadPoolTaskExecutor();
            executor.setCorePoolSize(2);
            executor.setMaxPoolSize(2);
            executor.setQueueCapacity(256);
            executor.setThreadNamePrefix("course-mail-");
            return executor;
        }
    }
}
