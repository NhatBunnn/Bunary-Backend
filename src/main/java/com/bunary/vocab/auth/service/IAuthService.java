package com.bunary.vocab.auth.service;

import com.bunary.vocab.auth.dto.response.AuthResponseDTO;
import com.bunary.vocab.auth.dto.response.VerifyCodeReponseDTO;
import com.bunary.vocab.auth.dto.request.ResetPasswordRequestDTO;
import com.bunary.vocab.user.dto.request.UserRequestDTO;

public interface IAuthService {
    // boolean verifyCode(VerifyCodeReponseDTO verifyCode);

    // boolean sendCode(UserRequestDTO user);

    boolean register(UserRequestDTO user) throws Exception;

    AuthResponseDTO Login(UserRequestDTO user) throws Exception;

    AuthResponseDTO authenticateWithGoogle(String code);

    AuthResponseDTO RefreshAccessToken(String refreshToken) throws Exception;

    AuthResponseDTO Logout(String refreshToken) throws Exception;

    void forgotPasswordSendOtp(String email);

    void resetPassword(ResetPasswordRequestDTO request);
}
