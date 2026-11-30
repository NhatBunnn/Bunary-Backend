package com.bunary.vocab.common.service.email;

public interface IEmailService {
    void sendVerificationCode(String toEmail, String code);

    void sendForgotPasswordCode(String toEmail, String code);
}
