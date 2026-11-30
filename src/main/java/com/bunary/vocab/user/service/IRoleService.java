package com.bunary.vocab.user.service;

import com.bunary.vocab.user.dto.response.RoleResDTO;
import com.bunary.vocab.user.model.Role;

public interface IRoleService {
    Role findByName(String name);

}
