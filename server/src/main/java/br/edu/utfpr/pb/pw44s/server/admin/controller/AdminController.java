package br.edu.utfpr.pb.pw44s.server.admin.controller;

import br.edu.utfpr.pb.pw44s.server.admin.dto.AdminDtos.*;
import br.edu.utfpr.pb.pw44s.server.admin.model.DocumentType;
import br.edu.utfpr.pb.pw44s.server.admin.service.*;
import br.edu.utfpr.pb.pw44s.server.model.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/admin")
@Validated
@SecurityRequirement(name = "bearerAuth")
@Tag(
  name = "Administracao",
  description = "Pedidos, dashboard e usuarios da PinkChic"
)
public class AdminController {

  private final AdminOrderService orders;
  private final AdminUserService users;
  private final AttachmentService attachments;

  public AdminController(
    AdminOrderService orders,
    AdminUserService users,
    AttachmentService attachments
  ) {
    this.orders = orders;
    this.users = users;
    this.attachments = attachments;
  }

  @GetMapping("/dashboard")
  public Dashboard dashboard() {
    return orders.dashboard();
  }

  @GetMapping("/orders")
  public PageResult<OrderSummary> list(
    @RequestParam(required = false) OrderStatus status,
    @RequestParam(required = false) @Size(max = 100) String client,
    @RequestParam(
      required = false
    ) @org.springframework.format.annotation.DateTimeFormat(
      iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE
    ) LocalDate start,
    @RequestParam(
      required = false
    ) @org.springframework.format.annotation.DateTimeFormat(
      iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE
    ) LocalDate end,
    @RequestParam(defaultValue = "0") @Min(0) int page,
    @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
    @RequestParam(defaultValue = "date") String sort,
    @RequestParam(defaultValue = "desc") String direction
  ) {
    return orders.list(status, client, start, end, page, size, sort, direction);
  }

  @GetMapping("/orders/{id}")
  public OrderDetail detail(@PathVariable @Positive long id) {
    return orders.detail(id);
  }

  @PatchMapping("/orders/{id}/status")
  @PreAuthorize("hasAnyRole('ADMIN','OPERADOR')")
  public OrderDetail status(
    @PathVariable @Positive long id,
    @RequestBody @Valid StatusChange request,
    @AuthenticationPrincipal User actor
  ) {
    return orders.changeStatus(id, request.status(), actor);
  }

  @PostMapping(
    value = "/orders/{id}/attachments",
    consumes = MediaType.MULTIPART_FORM_DATA_VALUE
  )
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('ADMIN','OPERADOR')")
  public Attachment upload(
    @PathVariable @Positive long id,
    @RequestParam DocumentType type,
    @RequestPart MultipartFile file,
    @AuthenticationPrincipal User actor
  ) throws IOException {
    return attachments.upload(id, type, file, actor);
  }

  @GetMapping("/orders/{orderId}/attachments/{id}")
  public ResponseEntity<Resource> file(
    @PathVariable @Positive long orderId,
    @PathVariable @Positive long id,
    @RequestParam(defaultValue = "false") boolean download
  ) {
    var a = attachments.metadata(orderId, id);
    var disposition = (
      download ? ContentDisposition.attachment() : ContentDisposition.inline()
    )
      .filename(a.getFilename(), StandardCharsets.UTF_8)
      .build();
    return ResponseEntity.ok()
      .contentType(MediaType.parseMediaType(a.getContentType()))
      .contentLength(a.getSize())
      .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
      .header("X-Content-Type-Options", "nosniff")
      .cacheControl(CacheControl.noStore())
      .body(attachments.resource(a));
  }

  @GetMapping("/users")
  @PreAuthorize("hasRole('ADMIN')")
  public PageResult<UserView> users(
    @RequestParam(defaultValue = "0") @Min(0) int page,
    @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
  ) {
    return users.list(page, size);
  }

  @PatchMapping("/users/{id}/access")
  @PreAuthorize("hasRole('ADMIN')")
  public UserView access(
    @PathVariable @Positive long id,
    @RequestBody @Valid UserAccess request,
    @AuthenticationPrincipal User actor
  ) {
    return users.update(id, request, actor);
  }
}
