package com.example.AtlazDB.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.example.AtlazDB.dto.LoginRequestDTO;
import com.example.AtlazDB.dto.LoginResponseDTO;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.service.AuthenticationFailedException;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private static final String EMAIL = "test@email.com";
    private static final String SECRET = "hash-value";

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthController controller;

    private static LoginRequestDTO credentials(String secret) {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail(EMAIL);
        dto.setPassword(secret);
        return dto;
    }

    @Test
    void shouldLoginWithValidCredentials() {
        User user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        ResponseEntity<LoginResponseDTO> response = controller.login(credentials(SECRET));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new LoginResponseDTO(1L, "TECNICO", "Test User"));
    }

    @Test
    void shouldRejectUnknownEmail() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        LoginRequestDTO dto = credentials(SECRET);

        assertThatThrownBy(() -> controller.login(dto))
                .isInstanceOf(AuthenticationFailedException.class)
                .hasMessage("Credenciais inválidas");
    }

    @Test
    void shouldRejectWrongSecret() {
        User user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        LoginRequestDTO dto = credentials("wrong");

        assertThatThrownBy(() -> controller.login(dto))
                .isInstanceOf(AuthenticationFailedException.class)
                .hasMessage("Credenciais inválidas");
    }
}
