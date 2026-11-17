package br.edu.utfpr.pb.pw44s.server.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.utfpr.pb.pw44s.server.model.Order;

import java.util.List;
public interface OrderRepository extends JpaRepository<Order, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Order>{
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select o from Order o where o.id = :id")
    java.util.Optional<Order> findLockedById(@org.springframework.data.repository.query.Param("id") Long id);

    @org.springframework.data.jpa.repository.Query("select o.status, count(o) from Order o group by o.status")
    List<Object[]> countByStatus();

    @org.springframework.data.jpa.repository.Query("select year(o.date), month(o.date), sum(o.total) from Order o where o.date >= :start and o.date < :end and o.status in :statuses group by year(o.date), month(o.date)")
    List<Object[]> monthlySales(java.time.LocalDateTime start, java.time.LocalDateTime end, List<br.edu.utfpr.pb.pw44s.server.model.OrderStatus> statuses);

    List<Order> findByUserId(Long userId);
}
