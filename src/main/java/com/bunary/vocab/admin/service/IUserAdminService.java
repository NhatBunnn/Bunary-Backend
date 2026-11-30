package com.bunary.vocab.admin.service;

import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.bunary.vocab.user.dto.response.UserResponseDTO;

public interface IUserAdminService {
    Page<UserResponseDTO> findAll(Map<String, String> params, Pageable pageable);

    UserResponseDTO toggleAdminRole(UUID userId);

    UserResponseDTO adjustCrystal(UUID userId, int amount, String reason);
}
