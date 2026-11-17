package br.edu.utfpr.pb.pw44s.server.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.*;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.*;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI openAPI() {
    var loginSchema = new ObjectSchema()
      .addProperty("username", new StringSchema().example("admin"))
      .addProperty(
        "password",
        new StringSchema().format("password").example("Senha123@")
      );
    loginSchema.setRequired(java.util.List.of("username", "password"));
    var login = new Operation()
      .summary("Autenticar uma conta ativa")
      .description(
        "Retorna token JWT e permissoes. Novas contas aguardam ativacao pelo ADMIN."
      )
      .addTagsItem("Autenticacao")
      .requestBody(
        new RequestBody()
          .required(true)
          .content(
            new Content().addMediaType(
              "application/json",
              new MediaType().schema(loginSchema)
            )
          )
      )
      .responses(
        new ApiResponses()
          .addApiResponse(
            "200",
            new ApiResponse().description("Token JWT e dados do usuario")
          )
          .addApiResponse(
            "401",
            new ApiResponse().description(
              "Credenciais invalidas ou conta inativa"
            )
          )
      );
    return new OpenAPI()
      .info(new Info().title("PinkChic - Administracao PW45S").version("2.0"))
      .components(
        new Components().addSecuritySchemes(
          "bearerAuth",
          new SecurityScheme()
            .type(SecurityScheme.Type.HTTP)
            .scheme("bearer")
            .bearerFormat("JWT")
        )
      )
      .path("/login", new PathItem().post(login));
  }
}
