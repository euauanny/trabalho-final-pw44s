package br.edu.utfpr.pb.pw44s.server.admin.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tb_email_notification")
@Getter
@Setter
@NoArgsConstructor
public class EmailNotification {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private Long orderId;
  private String recipient;
  private String subject;

  @Column(length = 4000)
  private String body;

  private java.time.LocalDateTime createdAt;
  private java.time.LocalDateTime sentAt;
  private int attempts;
  private java.time.LocalDateTime nextAttemptAt;

  @Column(length = 1000)
  private String lastError;
}
