package br.edu.utfpr.pb.pw44s.server.security;

import br.edu.utfpr.pb.pw44s.server.dto.AuthRequestDTO;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.security.dto.AuthenticationResponse;
import br.edu.utfpr.pb.pw44s.server.security.dto.UserResponseDTO;
import br.edu.utfpr.pb.pw44s.server.service.AuthService;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Date;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

@NoArgsConstructor
public class JWTAuthenticationFilter
  extends UsernamePasswordAuthenticationFilter
{

  private AuthenticationManager authenticationManager;
  private AuthService authService;

  public JWTAuthenticationFilter(
    AuthenticationManager authenticationManager,
    AuthService authService
  ) {
    this.authenticationManager = authenticationManager;
    this.authService = authService;
  }

  @Override
  public Authentication attemptAuthentication(
    HttpServletRequest request,
    @NonNull HttpServletResponse response
  ) throws AuthenticationException {
    try {
      AuthRequestDTO credentials = new ObjectMapper().readValue(
        request.getInputStream(),
        AuthRequestDTO.class
      );
      if (
        credentials == null ||
        credentials.getUsername() == null ||
        credentials.getUsername().isBlank() ||
        credentials.getUsername().length() > 50 ||
        credentials.getPassword() == null ||
        credentials.getPassword().isBlank() ||
        credentials.getPassword().length() > 72
      ) {
        throw new org.springframework.security.authentication.BadCredentialsException(
          "Credenciais invalidas."
        );
      }
      return authenticationManager.authenticate(
        UsernamePasswordAuthenticationToken.unauthenticated(
          credentials.getUsername(),
          credentials.getPassword()
        )
      );
    } catch (tools.jackson.core.JacksonException | IOException e) {
      throw new org.springframework.security.authentication.BadCredentialsException(
        "Credenciais invalidas.",
        e
      );
    }
  }

  @Override
  protected void successfulAuthentication(
    @NonNull HttpServletRequest request,
    HttpServletResponse response,
    @NonNull FilterChain chain,
    Authentication authResult
  ) throws IOException, ServletException {
    User user = (User) authService.loadUserByUsername(authResult.getName());
    String token = JWT.create()
      .withSubject(authResult.getName())
      .withExpiresAt(
        new Date(System.currentTimeMillis() + SecurityConstants.EXPIRATION_TIME)
      )
      .sign(Algorithm.HMAC512(SecurityConstants.SECRET));

    response.setContentType("application/json");
    response
      .getWriter()
      .write(
        new ObjectMapper().writeValueAsString(
          new AuthenticationResponse(token, new UserResponseDTO(user))
        )
      );
  }

  @Override
  protected void unsuccessfulAuthentication(
    HttpServletRequest request,
    HttpServletResponse response,
    AuthenticationException failed
  ) throws IOException, ServletException {
    response.setStatus(401);
    response.setContentType("application/json");
    response.setCharacterEncoding("UTF-8");
    response
      .getWriter()
      .write("{\"message\":\"Usuario ou senha invalidos, ou conta inativa.\"}");
  }

  @Override
  public AuthenticationSuccessHandler getSuccessHandler() {
    return super.getSuccessHandler();
  }
}
