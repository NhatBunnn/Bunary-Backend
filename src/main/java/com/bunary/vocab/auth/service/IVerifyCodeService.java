package com.bunary.vocab.auth.service;

import com.bunary.vocab.auth.dto.response.AuthResponseDTO;
import com.bunary.vocab.auth.dto.response.VerifyCodeReponseDTO;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.auth.model.VerifyCode;

/* 
    // LEGACY CODE
     * Old OTP verification flow using database.
     * Replaced by Redis-based OTP verification.
     */

public interface IVerifyCodeService {
    String generate6Digits();

    boolean sendCode(User user);

    AuthResponseDTO verifyCode(VerifyCodeReponseDTO verifyCode);

    void delete(VerifyCode verifyCode);

}
