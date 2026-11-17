package br.edu.utfpr.pb.pw44s.server.admin.dto;

import br.edu.utfpr.pb.pw44s.server.admin.model.*;
import br.edu.utfpr.pb.pw44s.server.model.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class AdminDtos {

  private AdminDtos() {}

  public record UserView(
    long id,
    String username,
    String displayName,
    String email,
    boolean active,
    Role role
  ) {
    public static UserView from(User u) {
      return new UserView(
        u.getId(),
        u.getUsername(),
        u.getDisplayName(),
        u.getEmail(),
        u.isActive(),
        u.getRole()
      );
    }
  }

  public record UserAccess(@NotNull Boolean active, @NotNull Role role) {}

  public record StatusChange(@NotNull OrderStatus status) {}

  public record Customer(long id, String name, String email) {}

  public record Item(
    Long productId,
    String name,
    BigDecimal price,
    Integer quantity
  ) {}

  public record Attachment(
    Long id,
    DocumentType type,
    String filename,
    String contentType,
    long size,
    LocalDateTime uploadedAt
  ) {
    public static Attachment from(OrderAttachment a) {
      return new Attachment(
        a.getId(),
        a.getType(),
        a.getFilename(),
        a.getContentType(),
        a.getSize(),
        a.getUploadedAt()
      );
    }
  }

  public record History(
    Long id,
    String actorName,
    LocalDateTime changedAt,
    OrderStatus previousStatus,
    OrderStatus newStatus
  ) {
    public static History from(OrderHistory h) {
      return new History(
        h.getId(),
        h.getActorName(),
        h.getChangedAt(),
        h.getPreviousStatus(),
        h.getNewStatus()
      );
    }
  }

  public record OrderSummary(
    Long id,
    LocalDateTime date,
    OrderStatus status,
    Customer customer,
    BigDecimal total
  ) {}

  public record OrderDetail(
    Long id,
    LocalDateTime date,
    OrderStatus status,
    Customer customer,
    String deliveryAddress,
    BigDecimal total,
    List<Item> items,
    List<Attachment> attachments,
    List<History> history,
    List<OrderStatus> allowedTransitions
  ) {}

  public record PageResult<T>(
    List<T> content,
    long totalElements,
    int totalPages,
    int number,
    int size
  ) {
    public static <T> PageResult<T> from(
      org.springframework.data.domain.Page<T> p
    ) {
      return new PageResult<>(
        p.getContent(),
        p.getTotalElements(),
        p.getTotalPages(),
        p.getNumber(),
        p.getSize()
      );
    }
  }

  public record MonthSales(String month, BigDecimal total) {}

  public record Dashboard(
    Map<OrderStatus, Long> counts,
    List<MonthSales> monthlySales
  ) {}
}
