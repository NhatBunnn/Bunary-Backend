package com.bunary.vocab.admin.controller;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.common.dto.response.PageResponseDTO;
import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.security.PermissionConstants;
import com.bunary.vocab.admin.service.IUserAdminService;
import com.bunary.vocab.util.PageableUtil;

import lombok.AllArgsConstructor;

@RequestMapping("/api/v1/admin")
@AllArgsConstructor
@RestController
public class UserAdminController {
    private final IUserAdminService userAdminService;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.USER_READ + "')")
    public ResponseEntity<?> findAllUsers(
            @RequestParam(required = false) Map<String, String> params,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String[] sort) throws Exception {

        Pageable pageable = PageableUtil.createPageable(page, size, sort);

        Page<UserResponseDTO> result = this.userAdminService.findAll(params, pageable);

        return ResponseEntity.ok()
                .body(SuccessReponseDTO.builder()
                        .timestamp(LocalDateTime.now())
                        .statusCode(200)
                        .message("Users retrieved successfully")
                        .data(result.getContent())
                        .pagination(new PageResponseDTO(result))
                        .build());
    }

    @PutMapping("/users/{id}/toggle-admin")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.USER_ROLE_MANAGE + "')")
    public ResponseEntity<?> toggleAdminRole(@PathVariable UUID id) {
        UserResponseDTO updated = this.userAdminService.toggleAdminRole(id);
        return ResponseEntity.ok()
                .body(SuccessReponseDTO.builder()
                        .timestamp(LocalDateTime.now())
                        .statusCode(200)
                        .message("User role updated successfully")
                        .data(updated)
                        .build());
    }

    @PatchMapping("/users/{id}/crystal")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('" + PermissionConstants.USER_CRYSTAL_ADJUST + "')")
    public ResponseEntity<?> adjustCrystal(
            @PathVariable UUID id,
            @RequestBody Map<String, Object> body) {
        int amount = Integer.parseInt(String.valueOf(body.getOrDefault("amount", 0)));
        String reason = body.get("reason") != null ? String.valueOf(body.get("reason")) : "";
        UserResponseDTO updated = this.userAdminService.adjustCrystal(id, amount, reason);
        return ResponseEntity.ok()
                .body(SuccessReponseDTO.builder()
                        .timestamp(LocalDateTime.now())
                        .statusCode(200)
                        .message("Crystal balance adjusted successfully")
                        .data(updated)
                        .build());
    }
}
