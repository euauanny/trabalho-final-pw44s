package br.edu.utfpr.pb.pw44s.server.admin.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tb_order_history")
@Getter
@Setter
@NoArgsConstructor
public class OrderHistory {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private Long orderId;
  private Long actorId;
  private String actorName;
  private java.time.LocalDateTime changedAt;

  @Enumerated(EnumType.STRING)
  private br.edu.utfpr.pb.pw44s.server.model.OrderStatus previousStatus;

  @Enumerated(EnumType.STRING)
  private br.edu.utfpr.pb.pw44s.server.model.OrderStatus newStatus;
}
