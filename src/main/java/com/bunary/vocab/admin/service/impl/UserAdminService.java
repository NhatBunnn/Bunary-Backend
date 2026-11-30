package com.bunary.vocab.admin.service.impl;


import com.bunary.vocab.admin.service.IUserAdminService;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.user.dto.response.RoleResDTO;
import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.user.model.Role;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.payment.model.CrystalTransaction;
import com.bunary.vocab.payment.model.enums.CrystalTransactionType;
import com.bunary.vocab.payment.repository.CrystalTransactionRepository;
import com.bunary.vocab.user.repository.RoleRepository;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.user.specification.UserSpec;

import jakarta.persistence.criteria.JoinType;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class UserAdminService implements IUserAdminService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CrystalTransactionRepository crystalTransactionRepository;

    @Override
    public Page<UserResponseDTO> findAll(Map<String, String> params, Pageable pageable) {
        Specification<User> spec = (root, query, cb) -> cb.isTrue(root.get("isEmailVerified"));

        String keyword = params != null ? params.get("keyword") : null;
        if (keyword != null && !keyword.isBlank()) {
            spec = spec.and(UserSpec.keyword(keyword));
        }

        spec = spec.and((root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("roles", JoinType.LEFT);
                query.distinct(true);
            }
            return cb.conjunction();
        });

        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        String sortParam = params != null ? params.get("sort") : null;
        if (sortParam != null && !sortParam.isBlank()) {
            String[] parts = sortParam.split(",");
            String field = parts[0].trim();
            Sort.Direction dir = (parts.length > 1 && parts[1].trim().equalsIgnoreCase("asc"))
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;

            switch (field.toLowerCase()) {
                case "createdat" -> sort = Sort.by(dir, "createdAt");
                case "fullname" -> sort = Sort.by(dir, "fullName");
            }
        }

        Pageable pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        Page<User> userPage = this.userRepository.findAll(spec, pageRequest);

        List<UserResponseDTO> dtos = userPage.getContent().stream()
                .map(this::toDto)
                .toList();

        return new PageImpl<>(dtos, pageable, userPage.getTotalElements());
    }

    @Override
    @Transactional
    public UserResponseDTO toggleAdminRole(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Role adminRole = roleRepository.findByName("ADMIN");
        if (adminRole == null) {
            adminRole = new Role();
            adminRole.setName("ADMIN");
            adminRole = roleRepository.save(adminRole);
        }

        Set<Role> roles = user.getRoles() != null ? new HashSet<>(user.getRoles()) : new HashSet<>();
        boolean hasAdmin = roles.stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r.getName()));
        if (hasAdmin) {
            roles.removeIf(r -> "ADMIN".equalsIgnoreCase(r.getName()));
        } else {
            roles.add(adminRole);
        }
        user.setRoles(roles);
        User saved = userRepository.save(user);
        return toDto(saved);
    }

    @Override
    @Transactional
    public UserResponseDTO adjustCrystal(UUID userId, int amount, String reason) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        long current = user.getCrystalBalance() != null ? user.getCrystalBalance() : 0L;
        long nextBalance = Math.max(0L, current + amount);
        user.setCrystalBalance(nextBalance);
        User saved = userRepository.save(user);

        CrystalTransaction tx = CrystalTransaction.builder()
                .user(saved)
                .amount(amount)
                .balanceAfter(nextBalance)
                .type(CrystalTransactionType.ADMIN_ADJUST)
                .description(reason != null && !reason.isBlank() ? reason : "Admin điều chỉnh số dư")
                .build();
        crystalTransactionRepository.save(tx);

        return toDto(saved);
    }

    private UserResponseDTO toDto(User u) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(u.getId());
        dto.setUsername(u.getUsername());
        dto.setAvatar(u.getAvatar());
        dto.setEmail(u.getEmail());
        dto.setFullName(u.getFullName());
        dto.setGender(u.getGender());
        dto.setAddress(u.getAddress());
        dto.setCrystalBalance(u.getCrystalBalance() != null ? u.getCrystalBalance() : 0L);
        dto.setRoles(u.getRoles().stream()
                .map(r -> new RoleResDTO(r.getId(), r.getName()))
                .collect(Collectors.toSet()));
        return dto;
    }
}
