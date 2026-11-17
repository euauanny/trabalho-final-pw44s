package br.edu.utfpr.pb.pw44s.server.admin.service;

import static org.springframework.http.HttpStatus.*;

import br.edu.utfpr.pb.pw44s.server.admin.dto.AdminDtos.*;
import br.edu.utfpr.pb.pw44s.server.model.*;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminUserService {

  private final UserRepository users;

  public AdminUserService(UserRepository users) {
    this.users = users;
  }

  @Transactional(readOnly = true)
  public PageResult<UserView> list(int page, int size) {
    return PageResult.from(
      users
        .findAll(PageRequest.of(page, size, Sort.by("id")))
        .map(UserView::from)
    );
  }

  @Transactional
  public UserView update(long id, UserAccess access, User actor) {
    // Bloqueia o proprio acesso para impedir ficar sem administrador ativo.
    if (
      id == actor.getId() && (!access.active() || access.role() != Role.ADMIN)
    ) throw new ResponseStatusException(
      CONFLICT,
      "Voce nao pode remover seu proprio acesso administrativo."
    );
    User u = users
      .findById(id)
      .orElseThrow(() ->
        new ResponseStatusException(NOT_FOUND, "Usuario nao encontrado.")
      );
    u.setActive(access.active());
    u.setRole(access.role());
    return UserView.from(users.save(u));
  }
}
