package com.bunary.vocab.auth.repository;


import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.auth.model.RefreshToken;
import com.bunary.vocab.user.model.User;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    RefreshToken save(RefreshToken refreshToken);

    RefreshToken findByRefreshTokenAndUserAndIsRevokedFalse(String refreshToken, User user);

    Optional<RefreshToken> findFirstByRefreshTokenAndUserOrderByIdDesc(String refreshToken, User user);

    void delete(RefreshToken refreshToken);
}
