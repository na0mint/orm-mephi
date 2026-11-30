package ru.mephi.orm;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.mail.internet.MimeMessage;
import java.util.Collections;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import ru.mephi.orm.service.Notifications;

@SpringBootTest(properties = {"app.mail.enabled=true",
        "app.mail.from=course@example.test", "spring.mail.host=localhost"})
@ActiveProfiles("test")
class MailNotificationIntegrationTest {
    @Autowired Notifications notifications;
    @Autowired CapturingMailSender mail;
    @Autowired TransactionTemplate transactions;

    @Test
    void sendsOnlyAfterCommit() throws Exception {
        transactions.executeWithoutResult(status -> {
            notifications.send("student@example.test", "Discarded", "The transaction was rolled back.");
            status.setRollbackOnly();
        });
        transactions.executeWithoutResult(status -> {
            notifications.send("student@example.test", "Новое задание", "Текст задания");
            assertThat(mail.messages).isEmpty();
        });

        var message = mail.messages.poll(5, TimeUnit.SECONDS);
        assertThat(message).isNotNull();
        assertThat(message.getSubject()).isEqualTo("Новое задание");
        assertThat(message.getContent()).isEqualTo("Текст задания");
        assertThat(mail.messages.poll(100, TimeUnit.MILLISECONDS)).isNull();
    }

    @TestConfiguration
    static class TestMail {
        @Bean
        CapturingMailSender capturingMailSender() {
            return new CapturingMailSender();
        }
    }

    static class CapturingMailSender extends JavaMailSenderImpl {
        private final BlockingQueue<MimeMessage> messages = new LinkedBlockingQueue<>();

        @Override
        public void send(MimeMessage... messages) {
            Collections.addAll(this.messages, messages);
        }
    }
}
