package br.edu.utfpr.pb.pw44s.server.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDTO {

    @jakarta.validation.constraints.NotBlank
    @Size(min = 4, max = 50)
    private String username;

    @jakarta.validation.constraints.NotBlank
    @Size(min = 4, max = 50)
    private String displayName;

    @jakarta.validation.constraints.NotBlank
    @Size(min = 6, max = 72)
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$")
    private String password;

    @jakarta.validation.constraints.NotBlank
    @Email
    @Size(max = 100)
    private String email;
}
