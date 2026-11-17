package br.edu.utfpr.pb.pw44s.server.admin.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tb_order_attachment")
@Getter
@Setter
@NoArgsConstructor
public class OrderAttachment {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private Long orderId;

  @Enumerated(EnumType.STRING)
  private DocumentType type;

  private String filename;
  private String storageKey;
  private String contentType;
  private long size;
  private Long uploadedBy;
  private java.time.LocalDateTime uploadedAt;
}
