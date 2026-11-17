package br.edu.utfpr.pb.pw44s.server.admin.repository;

import br.edu.utfpr.pb.pw44s.server.admin.model.OrderAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderAttachmentRepository
  extends JpaRepository<OrderAttachment, Long>
{
  java.util.List<OrderAttachment> findByOrderIdOrderByUploadedAtDesc(
    Long orderId
  );
  boolean existsByOrderIdAndType(
    Long orderId,
    br.edu.utfpr.pb.pw44s.server.admin.model.DocumentType type
  );
}
