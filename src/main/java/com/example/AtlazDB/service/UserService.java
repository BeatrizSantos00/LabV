package com.example.AtlazDB.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.AtlazDB.dto.UserRequestDTO;
import com.example.AtlazDB.enums.UserStatus;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.repository.ServiceOrderRepository;
import com.example.AtlazDB.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository repository;
    private final ServiceOrderRepository serviceOrderRepository;

    public UserService(UserRepository repository, ServiceOrderRepository serviceOrderRepository) {
        this.repository = repository;
        this.serviceOrderRepository = serviceOrderRepository;
    }

    public List<User> listAll() {
        return repository.findAll();
    }

    public User findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    public User save(UserRequestDTO dto) {
        UserStatus requestedStatus = parseStatus(dto.getUserStatus());

        User user = new User();
        user.setUserStatus(requestedStatus != null ? requestedStatus : UserStatus.DISPONIVEL);

        return repository.save(fill(user, dto));
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

    public User update(Long id, UserRequestDTO dto) {
        User user = findById(id);
        UserStatus requestedStatus = parseStatus(dto.getUserStatus());

        if (requestedStatus == UserStatus.DESLIGADO
                && serviceOrderRepository.existsByUserIdAndReturnDateIsNull(id)) {
            throw new BusinessRuleException(
                    "Não é possível inativar o técnico porque ele está vinculado a uma Ordem de Serviço em andamento.");
        }

        if (requestedStatus != null) {
            user.setUserStatus(requestedStatus);
        }

        return repository.save(fill(user, dto));
    }

    private static User fill(User user, UserRequestDTO dto) {
        user.setName(dto.getName());
        user.setRegistration(dto.getRegistrationNumber());
        user.setPasswordHash(dto.getPasswordHash());
        user.setEmail(dto.getEmail());
        user.setProfile(dto.getProfile());
        user.setCnhTypes(dto.getCnhTypes());
        return user;
    }

    private static UserStatus parseStatus(String rawStatus) {
        if (rawStatus == null) {
            return null;
        }
        try {
            return UserStatus.valueOf(rawStatus);
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleException("Invalid user status: " + rawStatus, ex);
        }
    }
}
