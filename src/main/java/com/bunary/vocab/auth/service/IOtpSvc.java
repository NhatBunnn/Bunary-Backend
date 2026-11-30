package com.bunary.vocab.auth.service;

import com.bunary.vocab.auth.dto.response.AuthResponseDTO;
import com.bunary.vocab.auth.dto.response.OtpResponseDTO;

public interface IOtpSvc {

    String generateOtp();

    void saveOtp(String email, String otp);

    String getOtp(String email);

    void deleteOtp(String email);

    void sendOtp(String email);

    void createResendCooldown(String email);

    boolean isResendAvailable(String email);

    int getAttempts(String email);

    int increaseAttempts(String email);

    void lockOtp(String email);

    boolean isOtpLocked(String email);

    AuthResponseDTO verifyOtp(OtpResponseDTO otpResponse);

    void sendForgotPasswordOtp(String email);

    void verifyForgotPasswordOtp(String email, String otp);

}
