package ru.mephi.orm.config;

import jakarta.mail.MessagingException;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.mephi.orm.service.Notifications;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "true")
public class MailNotifications {
    private final JavaMailSender mail;
    private final String sender;

    public MailNotifications(JavaMailSender mail, @Value("${app.mail.from}") String sender,
                             @Value("${spring.mail.host}") String host) {
        if (sender.isBlank() || host.isBlank()) {
            throw new IllegalStateException("Set MAIL_FROM and SMTP_HOST to enable email notifications");
        }
        this.mail = mail;
        this.sender = sender;
    }

    @Async("notificationExecutor")
    @TransactionalEventListener
    public void send(Notifications.Message event) {
        try {
            var message = mail.createMimeMessage();
            var helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            helper.setFrom(sender);
            helper.setTo(event.recipient());
            helper.setSubject(event.subject());
            helper.setText(event.body(), false);
            mail.send(message);
        } catch (MailException | MessagingException error) {
            log.warn("Course notification failed ({})", error.getClass().getSimpleName());
        }
    }
}
