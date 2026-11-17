package br.edu.utfpr.pb.pw44s.server.admin.service;

import static org.springframework.http.HttpStatus.*;

import br.edu.utfpr.pb.pw44s.server.admin.dto.AdminDtos.Attachment;
import br.edu.utfpr.pb.pw44s.server.admin.model.*;
import br.edu.utfpr.pb.pw44s.server.admin.repository.OrderAttachmentRepository;
import br.edu.utfpr.pb.pw44s.server.model.User;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import org.apache.tika.Tika;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AttachmentService {

  private static final Logger log = LoggerFactory.getLogger(
    AttachmentService.class
  );
  private static final long MAX_SIZE = 10 * 1024 * 1024;
  private final Path directory;
  private final OrderAttachmentRepository attachments;
  private final AdminOrderService orders;

  public AttachmentService(
    @Value("${app.storage.directory}") String directory,
    OrderAttachmentRepository attachments,
    AdminOrderService orders
  ) {
    this.directory = Path.of(directory).toAbsolutePath().normalize();
    this.attachments = attachments;
    this.orders = orders;
  }

  @Transactional
  public Attachment upload(
    long orderId,
    DocumentType type,
    MultipartFile file,
    User actor
  ) throws IOException {
    orders.require(orderId);
    if (
      file.isEmpty() || file.getSize() > MAX_SIZE
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Envie um arquivo entre 1 byte e 10 MB."
    );
    String mime;
    try (var in = file.getInputStream()) {
      mime = new Tika().detect(in);
    }
    Map<String, String> extensions = Map.of(
      "application/pdf",
      ".pdf",
      "image/png",
      ".png",
      "image/jpeg",
      ".jpg"
    );
    if (
      !extensions.containsKey(mime) || !mime.equals(file.getContentType())
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Tipo MIME invalido. Aceitos: PDF, PNG e JPEG; o conteudo deve corresponder ao tipo informado."
    );
    if (
      type == DocumentType.NOTA_FISCAL && !mime.equals("application/pdf")
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "A nota fiscal deve ser PDF."
    );
    String filename = Optional.ofNullable(file.getOriginalFilename())
      .orElse("documento")
      .replace('\\', '/');
    filename = filename
      .substring(filename.lastIndexOf('/') + 1)
      .replaceAll("[\\p{Cntrl}]", "_");
    if (
      filename.isBlank() || filename.length() > 200
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Nome do arquivo invalido (maximo 200 caracteres)."
    );
    String key = UUID.randomUUID() + extensions.get(mime);
    Files.createDirectories(directory);
    Path path = directory.resolve(key);
    try (var in = file.getInputStream()) {
      Files.copy(in, path);
    }
    TransactionSynchronizationManager.registerSynchronization(
      new TransactionSynchronization() {
        @Override
        public void afterCompletion(int status) {
          if (status != STATUS_COMMITTED) try {
            Files.deleteIfExists(path);
          } catch (IOException e) {
            log.error("attachment_cleanup_failed key={}", key, e);
          }
        }
      }
    );
    var a = new OrderAttachment();
    a.setOrderId(orderId);
    a.setType(type);
    a.setFilename(filename);
    a.setStorageKey(key);
    a.setContentType(mime);
    a.setSize(file.getSize());
    a.setUploadedBy(actor.getId());
    a.setUploadedAt(LocalDateTime.now());
    attachments.saveAndFlush(a);
    log.info(
      "attachment_uploaded orderId={} attachmentId={} actorId={} type={}",
      orderId,
      a.getId(),
      actor.getId(),
      type
    );
    return Attachment.from(a);
  }

  @Transactional(readOnly = true)
  public OrderAttachment metadata(long orderId, long id) {
    return attachments
      .findById(id)
      .filter(a -> a.getOrderId().equals(orderId))
      .orElseThrow(() ->
        new ResponseStatusException(NOT_FOUND, "Anexo nao encontrado.")
      );
  }

  public Resource resource(OrderAttachment a) {
    Path path = directory.resolve(a.getStorageKey()).normalize();
    if (
      !path.startsWith(directory) || !Files.isRegularFile(path)
    ) throw new ResponseStatusException(NOT_FOUND, "Arquivo nao encontrado.");
    return new FileSystemResource(path);
  }
}
