package br.edu.utfpr.pb.pw44s.server.admin.service;

import br.edu.utfpr.pb.pw44s.server.admin.repository.EmailNotificationRepository;
import java.time.LocalDateTime;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.*;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Service;

@Service
@EnableScheduling
@ConditionalOnProperty(
  name = "app.mail.enabled",
  havingValue = "true",
  matchIfMissing = true
)
public class EmailDispatcher {

  private static final Logger log = LoggerFactory.getLogger(
    EmailDispatcher.class
  );
  private final EmailNotificationRepository notifications;
  private final MailSender mail;
  private final String from;

  public EmailDispatcher(
    EmailNotificationRepository notifications,
    MailSender mail,
    @Value("${app.mail.from}") String from
  ) {
    this.notifications = notifications;
    this.mail = mail;
    this.from = from;
  }

  // A fila e gravada na mesma transacao do historico; so envia depois do commit.
  @Scheduled(fixedDelayString = "${app.mail.poll-delay:10000}")
  public void sendPending() {
    for (var email : notifications.findTop20BySentAtIsNullAndNextAttemptAtLessThanEqualOrderByIdAsc(
      LocalDateTime.now()
    )) {
      email.setAttempts(email.getAttempts() + 1);
      try {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email.getRecipient());
        message.setSubject(email.getSubject());
        message.setText(email.getBody());
        mail.send(message);
        email.setSentAt(LocalDateTime.now());
        email.setLastError(null);
        log.info(
          "order_email_sent orderId={} notificationId={} attempt={}",
          email.getOrderId(),
          email.getId(),
          email.getAttempts()
        );
      } catch (MailException ex) {
        email.setLastError(ex.getClass().getSimpleName());
        email.setNextAttemptAt(
          LocalDateTime.now().plusMinutes(Math.min(email.getAttempts(), 30))
        );
        log.error(
          "order_email_failed orderId={} notificationId={} attempt={} error={}",
          email.getOrderId(),
          email.getId(),
          email.getAttempts(),
          ex.getClass().getSimpleName()
        );
      }
      notifications.save(email);
    }
  }
}
