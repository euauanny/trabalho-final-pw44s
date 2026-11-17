package br.edu.utfpr.pb.pw44s.server;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(
  properties = "spring.datasource.url=jdbc:h2:mem:context_only;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
)
class ServerApplicationTests {

  @Test
  void contextLoads() {}
}
