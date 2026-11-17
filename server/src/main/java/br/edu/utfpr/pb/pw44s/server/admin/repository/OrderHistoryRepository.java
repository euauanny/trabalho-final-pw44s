package br.edu.utfpr.pb.pw44s.server.admin.repository;

import br.edu.utfpr.pb.pw44s.server.admin.model.OrderHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderHistoryRepository
  extends JpaRepository<OrderHistory, Long>
{
  java.util.List<OrderHistory> findByOrderIdOrderByChangedAtAscIdAsc(
    Long orderId
  );
}
