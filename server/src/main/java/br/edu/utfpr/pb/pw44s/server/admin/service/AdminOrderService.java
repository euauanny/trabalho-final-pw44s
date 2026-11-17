package br.edu.utfpr.pb.pw44s.server.admin.service;

import static org.springframework.http.HttpStatus.*;

import br.edu.utfpr.pb.pw44s.server.admin.dto.AdminDtos.*;
import br.edu.utfpr.pb.pw44s.server.admin.model.*;
import br.edu.utfpr.pb.pw44s.server.admin.repository.*;
import br.edu.utfpr.pb.pw44s.server.model.*;
import br.edu.utfpr.pb.pw44s.server.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.slf4j.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminOrderService {

  private static final Logger log = LoggerFactory.getLogger(
    AdminOrderService.class
  );
  private final OrderRepository orders;
  private final UserRepository users;
  private final OrderHistoryRepository history;
  private final OrderAttachmentRepository attachments;
  private final EmailNotificationRepository notifications;

  public AdminOrderService(
    OrderRepository orders,
    UserRepository users,
    OrderHistoryRepository history,
    OrderAttachmentRepository attachments,
    EmailNotificationRepository notifications
  ) {
    this.orders = orders;
    this.users = users;
    this.history = history;
    this.attachments = attachments;
    this.notifications = notifications;
  }

  private Customer customer(Order order) {
    User u = users
      .findById(order.getUserId())
      .orElseThrow(() ->
        new ResponseStatusException(
          CONFLICT,
          "Cliente do pedido nao encontrado."
        )
      );
    return new Customer(u.getId(), u.getDisplayName(), u.getEmail());
  }

  @Transactional(readOnly = true)
  public PageResult<OrderSummary> list(
    OrderStatus status,
    String client,
    LocalDate start,
    LocalDate end,
    int page,
    int size,
    String sort,
    String direction
  ) {
    if (
      !Set.of("id", "date", "total", "status").contains(sort) ||
      !Set.of("asc", "desc").contains(direction)
    ) throw new ResponseStatusException(BAD_REQUEST, "Ordenacao invalida.");
    if (
      start != null && end != null && end.isBefore(start)
    ) throw new ResponseStatusException(BAD_REQUEST, "Periodo invalido.");
    Specification<Order> spec = (r, q, b) -> {
      var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
      if (status != null) predicates.add(b.equal(r.get("status"), status));
      if (start != null) predicates.add(
        b.greaterThanOrEqualTo(r.get("date"), start.atStartOfDay())
      );
      if (end != null) predicates.add(
        b.lessThan(r.get("date"), end.plusDays(1).atStartOfDay())
      );
      if (client != null && !client.isBlank()) {
        var sub = q.subquery(Long.class);
        var u = sub.from(User.class);
        String pattern =
          "%" +
          client
            .toLowerCase(Locale.ROOT)
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_") +
          "%";
        sub
          .select(u.get("id"))
          .where(
            b.or(
              b.like(b.lower(u.get("displayName")), pattern, '\\'),
              b.like(b.lower(u.get("email")), pattern, '\\')
            )
          );
        predicates.add(r.get("userId").in(sub));
      }
      return b.and(
        predicates.toArray(jakarta.persistence.criteria.Predicate[]::new)
      );
    };
    Sort ordering = Sort.by(Sort.Direction.fromString(direction), sort);
    if (!sort.equals("id")) ordering = ordering.and(Sort.by("id"));
    return PageResult.from(
      orders
        .findAll(spec, PageRequest.of(page, size, ordering))
        .map(o ->
          new OrderSummary(
            o.getId(),
            o.getDate(),
            o.getStatus(),
            customer(o),
            o.getTotal()
          )
        )
    );
  }

  public Order require(long id) {
    return orders
      .findById(id)
      .orElseThrow(() ->
        new ResponseStatusException(NOT_FOUND, "Pedido nao encontrado.")
      );
  }

  @Transactional(readOnly = true)
  public OrderDetail detail(long id) {
    Order o = require(id);
    return new OrderDetail(
      o.getId(),
      o.getDate(),
      o.getStatus(),
      customer(o),
      o.getDeliveryAddress(),
      o.getTotal(),
      o
        .getItems()
        .stream()
        .map(i ->
          new Item(
            i.getProduct().getId(),
            i.getProduct().getName(),
            i.getPrice(),
            i.getQuantity()
          )
        )
        .toList(),
      attachments
        .findByOrderIdOrderByUploadedAtDesc(id)
        .stream()
        .map(Attachment::from)
        .toList(),
      history
        .findByOrderIdOrderByChangedAtAscIdAsc(id)
        .stream()
        .map(History::from)
        .toList(),
      Arrays.stream(OrderStatus.values())
        .filter(o.getStatus()::canTransitionTo)
        .toList()
    );
  }

  @Transactional
  public OrderDetail changeStatus(long id, OrderStatus next, User actor) {
    Order o = orders
      .findLockedById(id)
      .orElseThrow(() ->
        new ResponseStatusException(NOT_FOUND, "Pedido nao encontrado.")
      );
    OrderStatus previous = o.getStatus();
    if (!previous.canTransitionTo(next)) throw new ResponseStatusException(
      CONFLICT,
      "Transicao de " + previous + " para " + next + " nao permitida."
    );
    if (
      next == OrderStatus.EM_TRANSPORTE &&
      !attachments.existsByOrderIdAndType(id, DocumentType.NOTA_FISCAL)
    ) throw new ResponseStatusException(
      CONFLICT,
      "Anexe uma nota fiscal PDF antes de enviar para transporte."
    );
    o.setStatus(next);
    orders.save(o);
    var h = new OrderHistory();
    h.setOrderId(id);
    h.setActorId(actor.getId());
    h.setActorName(actor.getDisplayName());
    h.setChangedAt(LocalDateTime.now());
    h.setPreviousStatus(previous);
    h.setNewStatus(next);
    history.save(h);
    Customer c = customer(o);
    var email = new EmailNotification();
    email.setOrderId(id);
    email.setRecipient(c.email());
    email.setSubject("PinkChic: pedido #" + id + " atualizado");
    email.setBody(
      "Ola, " +
        c.name() +
        "!\nSeu pedido #" +
        id +
        " mudou de " +
        previous +
        " para " +
        next +
        ".\nEquipe PinkChic"
    );
    email.setCreatedAt(LocalDateTime.now());
    email.setNextAttemptAt(LocalDateTime.now());
    notifications.save(email);
    log.info(
      "order_status_updated orderId={} actorId={} previous={} next={} emailQueued=true",
      id,
      actor.getId(),
      previous,
      next
    );
    return detail(id);
  }

  @Transactional(readOnly = true)
  public Dashboard dashboard() {
    var counts = new EnumMap<OrderStatus, Long>(OrderStatus.class);
    for (var s : OrderStatus.values()) counts.put(s, 0L);
    orders
      .countByStatus()
      .forEach(row -> counts.put((OrderStatus) row[0], (Long) row[1]));
    YearMonth current = YearMonth.now(),
      first = current.minusMonths(11);
    Map<YearMonth, BigDecimal> totals = new HashMap<>();
    for (Object[] row : orders.monthlySales(
      first.atDay(1).atStartOfDay(),
      current.plusMonths(1).atDay(1).atStartOfDay(),
      List.of(
        OrderStatus.PAGO,
        OrderStatus.EM_SEPARACAO,
        OrderStatus.EM_TRANSPORTE,
        OrderStatus.ENTREGUE
      )
    ))
      totals.put(
        YearMonth.of(
          ((Number) row[0]).intValue(),
          ((Number) row[1]).intValue()
        ),
        (BigDecimal) row[2]
      );
    List<MonthSales> months = new ArrayList<>();
    for (int i = 0; i < 12; i++) {
      var month = first.plusMonths(i);
      months.add(
        new MonthSales(
          month.toString(),
          totals.getOrDefault(month, BigDecimal.ZERO)
        )
      );
    }
    return new Dashboard(counts, months);
  }
}
