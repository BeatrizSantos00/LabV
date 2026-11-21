package com.example.AtlazDB.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import com.example.AtlazDB.dto.UserRequestDTO;
import com.example.AtlazDB.dto.UserResponseDTO;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.service.UserService;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService service;

    @InjectMocks
    private UserController controller;

    @Test
    void shouldListUsersAsResponseDtos() {
        User user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        when(service.listAll()).thenReturn(List.of(user));

        List<UserResponseDTO> result = controller.list();

        assertThat(result).containsExactly(new UserResponseDTO(user));
    }

    @Test
    void shouldFindUserAsResponseDto() {
        User user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        when(service.findById(1L)).thenReturn(user);

        assertThat(controller.findById(1L)).isEqualTo(new UserResponseDTO(user));
    }

    @Test
    void shouldCreateUser() {
        User user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        UserRequestDTO dto = new UserRequestDTO();
        when(service.save(dto)).thenReturn(user);

        assertThat(controller.create(dto)).isSameAs(user);
    }

    @Test
    void shouldUpdateUser() {
        User user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        UserRequestDTO dto = new UserRequestDTO();
        when(service.update(1L, dto)).thenReturn(user);

        assertThat(controller.update(1L, dto)).isSameAs(user);
    }

    @Test
    void shouldDeleteUser() {
        controller.delete(1L);

        verify(service).delete(1L);
    }

    @Test
    void shouldListUserStatuses() {
        ResponseEntity<UserStatus[]> response = controller.getUserStatuses();

        assertThat(response.getBody()).containsExactly(UserStatus.values());
    }
}
