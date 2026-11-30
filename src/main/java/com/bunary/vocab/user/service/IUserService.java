package com.bunary.vocab.user.service;

import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.user.dto.request.UserRequestDTO;
import com.bunary.vocab.user.model.User;

public interface IUserService {
    User save(User user);

    User findByEmail(String email);

    Page<UserResponseDTO> findAllSuggestions(int pageSize);

    UserResponseDTO findById(UUID userId);

    boolean existsByEmail(String email);

    long deleteByIsEmailVerified(boolean isVerifed);

    UserResponseDTO updateUser(String userId, UserRequestDTO userDTO, MultipartFile file);

    Page<UserResponseDTO> searchUsers(String keyword, Pageable pageable);

    UserResponseDTO findByUsername(String username);
}
