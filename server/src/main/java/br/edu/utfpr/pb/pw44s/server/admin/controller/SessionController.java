package br.edu.utfpr.pb.pw44s.server.admin.controller;

import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.security.dto.UserResponseDTO;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class SessionController {

  @GetMapping("/auth/session")
  public UserResponseDTO session(@AuthenticationPrincipal User user) {
    return new UserResponseDTO(user);
  }
}
