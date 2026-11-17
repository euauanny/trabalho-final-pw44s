package br.edu.utfpr.pb.pw44s.server.admin.repository;

import br.edu.utfpr.pb.pw44s.server.admin.model.EmailNotification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailNotificationRepository
  extends JpaRepository<EmailNotification, Long>
{
  java.util.List<EmailNotification> findTop20BySentAtIsNullAndNextAttemptAtLessThanEqualOrderByIdAsc(
    java.time.LocalDateTime now
  );
}
