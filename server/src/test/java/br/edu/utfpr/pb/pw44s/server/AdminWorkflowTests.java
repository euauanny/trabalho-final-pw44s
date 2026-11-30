package br.edu.utfpr.pb.pw44s.server;

import static org.junit.jupiter.api.Assertions.*;

import br.edu.utfpr.pb.pw44s.server.admin.repository.*;
import br.edu.utfpr.pb.pw44s.server.model.OrderStatus;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AdminWorkflowTests {

  @LocalServerPort
  int port;

  @Autowired
  OrderHistoryRepository history;

  @Autowired
  EmailNotificationRepository emails;

  private final HttpClient client = HttpClient.newHttpClient();
  private final ObjectMapper json = new ObjectMapper();

  private HttpResponse<String> request(
    String method,
    String path,
    String token,
    String body
  ) throws Exception {
    var builder = HttpRequest.newBuilder(
      URI.create("http://localhost:" + port + path)
    ).header("Content-Type", "application/json");
    if (token != null) builder.header("Authorization", "Bearer " + token);
    return client.send(
      builder
        .method(
          method,
          body == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body)
        )
        .build(),
      HttpResponse.BodyHandlers.ofString()
    );
  }

  private String login(String name) throws Exception {
    var r = request(
      "POST",
      "/login",
      null,
      "{\"username\":\"" + name + "\",\"password\":\"Senha123@\"}"
    );
    assertEquals(200, r.statusCode(), r.body());
    return json.readTree(r.body()).get("token").asText();
  }

  private HttpResponse<String> upload(
    String token,
    String kind,
    String mime,
    byte[] bytes
  ) throws Exception {
    String boundary = "PinkChicTestBoundary";
    String head =
      "--" +
      boundary +
      "\r\nContent-Disposition: form-data; name=\"type\"\r\n\r\n" +
      kind +
      "\r\n--" +
      boundary +
      "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"invoice.pdf\"\r\nContent-Type: " +
      mime +
      "\r\n\r\n";
    var output = new java.io.ByteArrayOutputStream();
    output.write(head.getBytes(StandardCharsets.UTF_8));
    output.write(bytes);
    output.write(
      ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8)
    );
    var r = HttpRequest.newBuilder(
      URI.create("http://localhost:" + port + "/admin/orders/1/attachments")
    )
      .header("Authorization", "Bearer " + token)
      .header("Content-Type", "multipart/form-data; boundary=" + boundary)
      .POST(HttpRequest.BodyPublishers.ofByteArray(output.toByteArray()))
      .build();
    return client.send(r, HttpResponse.BodyHandlers.ofString());
  }

  @Test
  void completeAdministrativeWorkflow() throws Exception {
    assertEquals(401, request("POST", "/login", null, "{}").statusCode());
    assertEquals(
      401,
      request("POST", "/login", null, "invalid-json").statusCode()
    );
    String admin = login("admin"),
      operator = login("operador"),
      viewer = login("visualizador");
    assertEquals(
      401,
      request("GET", "/admin/dashboard", null, null).statusCode()
    );
    assertEquals(
      401,
      request("GET", "/admin/dashboard", "invalid", null).statusCode()
    );
    for (String token : new String[] { admin, operator, viewer })
      assertEquals(
        200,
        request("GET", "/admin/dashboard", token, null).statusCode()
      );
    var dashboard = json.readTree(
      request("GET", "/admin/dashboard", viewer, null).body()
    );
    assertEquals(12, dashboard.get("monthlySales").size());
    assertEquals(6, dashboard.get("counts").size());
    assertEquals(
      403,
      request("GET", "/admin/users", viewer, null).statusCode()
    );
    assertEquals(
      403,
      request(
        "PATCH",
        "/admin/users/1/access",
        operator,
        "{\"active\":true,\"role\":\"ADMIN\"}"
      ).statusCode()
    );
    assertEquals(
      403,
      request(
        "PATCH",
        "/admin/orders/1/status",
        viewer,
        "{\"status\":\"PAGO\"}"
      ).statusCode()
    );
    assertEquals(
      403,
      upload(
        viewer,
        "NOTA_FISCAL",
        "application/pdf",
        "%PDF-1.4\n%%EOF".getBytes()
      ).statusCode()
    );
    assertEquals(403, request("PUT", "/orders/1", operator, "{}").statusCode());
    var signup = request(
      "POST",
      "/users",
      null,
      "{\"username\":\"novo_teste\",\"displayName\":\"Novo Usuario\",\"email\":\"novo@example.com\",\"password\":\"Senha123@\",\"active\":true,\"role\":\"ADMIN\"}"
    );
    // Campos extras nao podem promover o autocadastro.
    assertEquals(201, signup.statusCode(), signup.body());
    assertEquals(
      401,
      request(
        "POST",
        "/login",
        null,
        "{\"username\":\"novo_teste\",\"password\":\"Senha123@\"}"
      ).statusCode()
    );
    var all = json
      .readTree(request("GET", "/admin/users", admin, null).body())
      .get("content");
    long newId = 0;
    for (var u : all)
      if (u.get("username").asText().equals("novo_teste")) {
        newId = u.get("id").asLong();
        assertFalse(u.get("active").asBoolean());
        assertTrue(u.get("role").isNull());
      }
    assertTrue(newId > 0);
    assertEquals(
      200,
      request(
        "PATCH",
        "/admin/users/" + newId + "/access",
        admin,
        "{\"active\":true,\"role\":\"VISUALIZADOR\"}"
      ).statusCode()
    );
    String newToken = login("novo_teste");
    assertEquals(
      200,
      request("GET", "/admin/orders", newToken, null).statusCode()
    );
    assertEquals(
      200,
      request(
        "PATCH",
        "/admin/users/" + newId + "/access",
        admin,
        "{\"active\":false,\"role\":\"VISUALIZADOR\"}"
      ).statusCode()
    );
    assertEquals(
      401,
      request("GET", "/admin/orders", newToken, null).statusCode()
    );
    assertEquals(
      409,
      request(
        "PATCH",
        "/admin/users/1/access",
        admin,
        "{\"active\":false,\"role\":\"ADMIN\"}"
      ).statusCode()
    );
    assertEquals(
      400,
      request("PATCH", "/admin/orders/1/status", operator, "{}").statusCode()
    );
    assertEquals(
      400,
      request("GET", "/admin/orders?page=-1", admin, null).statusCode()
    );
    assertEquals(
      400,
      request("GET", "/admin/orders?sort=password", admin, null).statusCode()
    );
    assertEquals(
      400,
      request(
        "GET",
        "/admin/orders?start=2026-02-01&end=2026-01-01",
        admin,
        null
      ).statusCode()
    );
    var page = json.readTree(
      request(
        "GET",
        "/admin/orders?size=2&sort=total&direction=asc&client=Cliente",
        viewer,
        null
      ).body()
    );
    assertEquals(2, page.get("content").size());
    assertTrue(page.get("totalElements").asLong() >= 14);
    assertEquals(
      404,
      request("GET", "/admin/orders/99999", viewer, null).statusCode()
    );
    assertEquals(
      409,
      request(
        "PATCH",
        "/admin/orders/1/status",
        operator,
        "{\"status\":\"ENTREGUE\"}"
      ).statusCode()
    );
    for (String next : new String[] { "PAGO", "EM_SEPARACAO" })
      assertEquals(
        200,
        request(
          "PATCH",
          "/admin/orders/1/status",
          operator,
          "{\"status\":\"" + next + "\"}"
        ).statusCode()
      );
    assertEquals(
      409,
      request(
        "PATCH",
        "/admin/orders/1/status",
        operator,
        "{\"status\":\"EM_TRANSPORTE\"}"
      ).statusCode()
    );
    assertEquals(
      400,
      upload(
        operator,
        "NOTA_FISCAL",
        "application/pdf",
        "arquivo falso".getBytes()
      ).statusCode()
    );
    var attachment = upload(
      operator,
      "NOTA_FISCAL",
      "application/pdf",
      "%PDF-1.4\n1 0 obj <<>> endobj\n%%EOF".getBytes()
    );
    assertEquals(201, attachment.statusCode(), attachment.body());
    long fileId = json.readTree(attachment.body()).get("id").asLong();
    var file = request(
      "GET",
      "/admin/orders/1/attachments/" + fileId + "?download=true",
      viewer,
      null
    );
    assertEquals(200, file.statusCode());
    assertTrue(
      file
        .headers()
        .firstValue("content-disposition")
        .orElse("")
        .startsWith("attachment")
    );
    assertEquals(
      404,
      request(
        "GET",
        "/admin/orders/2/attachments/" + fileId,
        viewer,
        null
      ).statusCode()
    );
    for (String next : new String[] { "EM_TRANSPORTE", "ENTREGUE" })
      assertEquals(
        200,
        request(
          "PATCH",
          "/admin/orders/1/status",
          operator,
          "{\"status\":\"" + next + "\"}"
        ).statusCode()
      );
    assertEquals(
      409,
      request(
        "PATCH",
        "/admin/orders/1/status",
        operator,
        "{\"status\":\"CANCELADO\"}"
      ).statusCode()
    );
    assertEquals(
      409,
      request(
        "PATCH",
        "/admin/orders/2/status",
        operator,
        "{\"status\":\"PAGO\"}"
      ).statusCode()
    );
    var changes = history.findByOrderIdOrderByChangedAtAscIdAsc(1L);
    assertEquals(4, changes.size());
    assertEquals(OrderStatus.ENTREGUE, changes.get(3).getNewStatus());
    assertEquals(4, emails.count());
    assertTrue(
      emails
        .findAll()
        .stream()
        .allMatch(e -> e.getRecipient().equals("cliente@example.com"))
    );
    assertEquals(200, request("GET", "/v3/api-docs", null, null).statusCode());
  }

  @Test
  void browserCanPreflightAdministrativePatches() throws Exception {
    for (String path : new String[]{"/admin/users/5/access", "/admin/orders/1/status"}) {
      var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
          .header("Origin", "http://localhost:5173")
          .header("Access-Control-Request-Method", "PATCH")
          .header("Access-Control-Request-Headers", "authorization,content-type")
          .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
      var response = client.send(request, HttpResponse.BodyHandlers.ofString());
      assertEquals(200, response.statusCode(), response.body());
      assertTrue(response.headers().firstValue("Access-Control-Allow-Methods").orElse("").contains("PATCH"));
      assertTrue(response.headers().firstValue("Access-Control-Allow-Origin").isPresent());
    }
  }
}
