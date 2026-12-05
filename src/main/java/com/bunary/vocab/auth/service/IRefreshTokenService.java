package com.bunary.vocab.auth.service;

import java.util.Optional;

import com.bunary.vocab.auth.model.RefreshToken;
import com.bunary.vocab.user.model.User;

public interface IRefreshTokenService {
    RefreshToken save(RefreshToken refreshToken);

    RefreshToken findByRefreshTokenAndUser(String refreshToken, User user);

    Optional<RefreshToken> findLatestByRefreshTokenAndUser(String refreshToken, User user);

    void delete(RefreshToken refreshToken);

    void update(RefreshToken refreshToken);
}
