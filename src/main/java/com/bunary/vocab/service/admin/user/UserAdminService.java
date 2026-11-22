package com.bunary.vocab.service.admin.user;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.bunary.vocab.dto.reponse.RoleResDTO;
import com.bunary.vocab.dto.reponse.UserResponseDTO;
import com.bunary.vocab.model.User;
import com.bunary.vocab.repository.UserRepository;
import com.bunary.vocab.service.specification.UserSpec;

import jakarta.persistence.criteria.JoinType;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class UserAdminService implements IUserAdminService {
    private final UserRepository userRepository;

    @Override
    public Page<UserResponseDTO> findAll(Map<String, String> params, Pageable pageable) {
        // 1. Build filter
        Specification<User> spec = (root, query, cb) -> cb.isTrue(root.get("isEmailVerified"));

        String keyword = params.get("keyword");
        if (keyword != null && !keyword.isBlank()) {
            spec = spec.and(UserSpec.keyword(keyword));
        }

        // Fetch join roles (avoid N+1, only for data query)
        spec = spec.and((root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("roles", JoinType.LEFT);
                query.distinct(true);
            }
            return cb.conjunction();
        });

        // 2. Dynamic sort
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        String sortParam = params.get("sort");
        if (sortParam != null && !sortParam.isBlank()) {
            String[] parts = sortParam.split(",");
            String field = parts[0].trim();
            Sort.Direction dir = (parts.length > 1 && parts[1].trim().equalsIgnoreCase("asc"))
                    ? Sort.Direction.ASC : Sort.Direction.DESC;

            switch (field.toLowerCase()) {
                case "createdat" -> sort = Sort.by(dir, "createdAt");
                case "fullname" -> sort = Sort.by(dir, "fullName");
            }
        }

        Pageable pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        Page<User> userPage = this.userRepository.findAll(spec, pageRequest);

        // 3. Map to DTO
        List<UserResponseDTO> dtos = userPage.getContent().stream()
                .map(u -> {
                    UserResponseDTO dto = new UserResponseDTO();
                    dto.setAvatar(u.getAvatar());
                    dto.setEmail(u.getEmail());
                    dto.setFullName(u.getFullName());
                    dto.setRoles(u.getRoles().stream()
                            .map(r -> new RoleResDTO(r.getId(), r.getName()))
                            .collect(Collectors.toSet()));
                    return dto;
                })
                .toList();

        return new PageImpl<>(dtos, pageable, userPage.getTotalElements());
    }
}
