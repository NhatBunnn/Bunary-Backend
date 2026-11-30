package com.bunary.vocab.config;

import java.util.HashSet;
import java.util.Set;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.user.model.Permission;
import com.bunary.vocab.user.model.Role;
import com.bunary.vocab.user.repository.PermissionRepository;
import com.bunary.vocab.user.repository.RoleRepository;
import com.bunary.vocab.security.PermissionConstants;

import lombok.RequiredArgsConstructor;

/**
 * Seeds baseline roles and permissions on startup so RBAC authorities are always available.
 */
@Component
@RequiredArgsConstructor
public class RbacDataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    @Override
    @Transactional
    public void run(String... args) {
        Set<Permission> allAdminPermissions = new HashSet<>();
        for (String permName : PermissionConstants.ALL_ADMIN_PERMISSIONS) {
            Permission permission = permissionRepository.findByName(permName)
                    .orElseGet(() -> {
                        Permission p = new Permission();
                        p.setName(permName);
                        return permissionRepository.save(p);
                    });
            allAdminPermissions.add(permission);
        }

        Role adminRole = roleRepository.findByRoleWithPermissions("ADMIN");
        if (adminRole == null) {
            adminRole = new Role();
            adminRole.setName("ADMIN");
        }
        adminRole.getPermissions().addAll(allAdminPermissions);
        roleRepository.save(adminRole);

        if (roleRepository.findByName("USER") == null) {
            Role userRole = new Role();
            userRole.setName("USER");
            roleRepository.save(userRole);
        }
    }
}
