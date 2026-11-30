package com.bunary.vocab.user.service.impl;


import com.bunary.vocab.user.service.IRoleService;
import org.springframework.stereotype.Service;

import com.bunary.vocab.user.dto.response.RoleResDTO;
import com.bunary.vocab.user.mapper.RoleMapper;
import com.bunary.vocab.user.model.Role;
import com.bunary.vocab.user.repository.RoleRepository;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
public class RoleService implements IRoleService {
    private final RoleRepository roleRepository;
    private final RoleMapper roleMapper;

    @Override
    public Role findByName(String name) {
        return this.roleRepository.findByName(name);
    }

}
