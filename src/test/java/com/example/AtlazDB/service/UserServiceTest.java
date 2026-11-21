package com.example.AtlazDB.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.AtlazDB.dto.UserRequestDTO;
import com.example.AtlazDB.enums.CnhType;
import com.example.AtlazDB.enums.Profile;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.support.TestData;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    private static final String NEW_NAME = "New Name";
    private static final String NEW_EMAIL = "new@email.com";
    private static final String NEW_HASH = "new-hash";

    private static final String EM_CAMPO = "EM_CAMPO";
    private static final String DESLIGADO = "DESLIGADO";

    @Mock
    private UserRepository repository;

    @Mock
    private ServiceOrderRepository serviceOrderRepository;

    @InjectMocks
    private UserService service;

    private static UserRequestDTO request(String status) {
        UserRequestDTO dto = new UserRequestDTO();
        dto.setName(NEW_NAME);
        dto.setRegistrationNumber("999");
        dto.setEmail(NEW_EMAIL);
        dto.setPasswordHash(NEW_HASH);
        dto.setProfile(Profile.ADMIN);
        dto.setUserStatus(status);
        dto.setCnhTypes(TestData.cnh(CnhType.A, CnhType.B));
        return dto;
    }

    private User existingUser() {
        User user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void shouldListAllUsers() {
        User user = TestData.user(1L, UserStatus.DISPONIVEL, CnhType.B);
        when(repository.findAll()).thenReturn(List.of(user));

        assertThat(service.listAll()).containsExactly(user);
    }

    @Test
    void shouldFindUserById() {
        User user = existingUser();

        assertThat(service.findById(1L)).isSameAs(user);
    }

    @Test
    void shouldFailWhenUserDoesNotExist() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found.");
    }

    @Test
    void shouldSaveUserAsAvailableWhenStatusIsNotInformed() {
        when(repository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = service.save(request(null));

        assertThat(saved.getUserStatus()).isEqualTo(UserStatus.DISPONIVEL);
        assertThat(saved.getName()).isEqualTo(NEW_NAME);
        assertThat(saved.getRegistration()).isEqualTo("999");
        assertThat(saved.getEmail()).isEqualTo(NEW_EMAIL);
        assertThat(saved.getPasswordHash()).isEqualTo(NEW_HASH);
        assertThat(saved.getProfile()).isEqualTo(Profile.ADMIN);
        assertThat(saved.getCnhTypes()).containsExactlyInAnyOrder(CnhType.A, CnhType.B);
    }

    @Test
    void shouldSaveUserWithInformedStatus() {
        when(repository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = service.save(request(EM_CAMPO));

        assertThat(saved.getUserStatus()).isEqualTo(UserStatus.EM_CAMPO);
    }

    @Test
    void shouldRejectInvalidStatusOnSave() {
        UserRequestDTO dto = request("INVALID");

        assertThatThrownBy(() -> service.save(dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Invalid user status: INVALID")
                .hasCauseInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).save(any(User.class));
    }

    @Test
    void shouldUpdateUserKeepingTheStatusWhenNotInformed() {
        User user = existingUser();
        when(repository.save(user)).thenReturn(user);

        User updated = service.update(1L, request(null));

        assertThat(updated.getUserStatus()).isEqualTo(UserStatus.DISPONIVEL);
        assertThat(updated.getName()).isEqualTo(NEW_NAME);
        assertThat(updated.getProfile()).isEqualTo(Profile.ADMIN);
    }

    @Test
    void shouldUpdateUserWithInformedStatus() {
        User user = existingUser();
        when(repository.save(user)).thenReturn(user);

        User updated = service.update(1L, request(EM_CAMPO));

        assertThat(updated.getUserStatus()).isEqualTo(UserStatus.EM_CAMPO);
    }

    @Test
    void shouldDeactivateUserWithoutOpenServiceOrder() {
        User user = existingUser();
        when(serviceOrderRepository.existsByUserIdAndReturnDateIsNull(1L)).thenReturn(false);
        when(repository.save(user)).thenReturn(user);

        User updated = service.update(1L, request(DESLIGADO));

        assertThat(updated.getUserStatus()).isEqualTo(UserStatus.DESLIGADO);
    }

    @Test
    void shouldNotDeactivateUserWithOpenServiceOrder() {
        existingUser();
        UserRequestDTO dto = request(DESLIGADO);
        when(serviceOrderRepository.existsByUserIdAndReturnDateIsNull(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, dto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Ordem de Serviço em andamento");
        verify(repository, never()).save(any(User.class));
    }

    @Test
    void shouldNotUpdateMissingUser() {
        UserRequestDTO dto = request(null);
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(1L, dto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldDeleteUser() {
        service.delete(1L);

        verify(repository).deleteById(1L);
    }
}
