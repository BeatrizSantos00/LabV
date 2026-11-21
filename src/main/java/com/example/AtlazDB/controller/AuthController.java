package com.example.AtlazDB.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.AtlazDB.dto.LoginRequestDTO;
import com.example.AtlazDB.dto.LoginResponseDTO;
import com.example.AtlazDB.model.User;
import com.example.AtlazDB.repository.UserRepository;
import com.example.AtlazDB.service.AuthenticationFailedException;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String INVALID_CREDENTIALS = "Credenciais inválidas";

    private final UserRepository userRepository;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@RequestBody LoginRequestDTO dto) {
        User user = userRepository.findByEmail(dto.getEmail())
                .orElseThrow(() -> new AuthenticationFailedException(INVALID_CREDENTIALS));

        if (!user.getPasswordHash().equals(dto.getPassword())) {
            throw new AuthenticationFailedException(INVALID_CREDENTIALS);
        }

        return ResponseEntity.ok(new LoginResponseDTO(user.getId(), user.getProfile().name(), user.getName()));
    }
}
