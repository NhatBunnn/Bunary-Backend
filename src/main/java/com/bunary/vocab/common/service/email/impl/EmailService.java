package com.bunary.vocab.common.service.email.impl;

import com.bunary.vocab.common.service.email.IEmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService implements IEmailService {
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Async
    @Override
    public void sendVerificationCode(String toEmail, String code) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("Bunary - Mã xác thực tài khoản");

            String htmlContent = """
                    <div style="font-family: 'Segoe UI', Arial, sans-serif; background: #ffffff; padding: 30px; text-align: center; color: #333; max-width: 420px; margin: auto; border-radius: 16px; box-shadow: 0 4px 20px rgba(0,0,0,0.08); border: 1px solid #edf2f7;">
                        <h2 style="margin-bottom: 8px; font-size: 24px; font-weight: 600; color: #4A90E2;">Mã Xác Thực</h2>
                        <p style="margin: 0; font-size: 15px; color: #555;">Sử dụng mã dưới đây để xác thực tài khoản của bạn</p>

                        <div style="margin: 20px 0; padding: 12px 24px; background: linear-gradient(135deg, #4A90E2, #50E3C2);
                                    color: white; border-radius: 8px; font-size: 24px; font-weight: 700;
                                    letter-spacing: 6px; display: inline-block; box-shadow: 0 4px 8px rgba(0,0,0,0.15);">
                            %s
                        </div>

                        <p style="font-size: 13px; color: #DC2626; margin: 10px 0 15px 0; font-weight: 500;">
                            Mã có hiệu lực trong vòng 5 phút.
                        </p>

                        <p style="font-size: 12px; color: #999; margin-top: 15px;">
                            Nếu bạn không yêu cầu mã này, bạn có thể bỏ qua email này.
                        </p>
                    </div>
                    """
                    .formatted(code);

            helper.setText(htmlContent, true);
            helper.setFrom(fromEmail);

            mailSender.send(mimeMessage);
        } catch (Exception e) {
            log.error("Failed to send verification email to {}: {}", toEmail, e.getMessage(), e);
        }
    }

    @Async
    @Override
    public void sendForgotPasswordCode(String toEmail, String code) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("Bunary - Đặt lại mật khẩu");

            String htmlContent = """
                    <div style="font-family: 'Segoe UI', Arial, sans-serif; background: #ffffff; padding: 30px; text-align: center; color: #333; max-width: 440px; margin: auto; border-radius: 16px; box-shadow: 0 4px 20px rgba(0,0,0,0.08); border: 1px solid #edf2f7;">
                        <div style="display: inline-block; padding: 10px; background: #EEF2FF; border-radius: 50%%; margin-bottom: 12px;">
                            <span style="font-size: 28px;">🔐</span>
                        </div>
                        <h2 style="margin: 0 0 10px 0; font-size: 22px; font-weight: 700; color: #1E293B;">Đặt lại mật khẩu</h2>
                        <p style="margin: 0 0 20px 0; font-size: 14px; color: #64748B; line-height: 1.5;">
                            Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản Bunary của bạn. Hãy sử dụng mã OTP dưới đây để hoàn tất:
                        </p>

                        <div style="margin: 20px 0; padding: 14px 28px; background: linear-gradient(135deg, #4F46E5, #06B6D4);
                                   color: white; border-radius: 12px; font-size: 26px; font-weight: 700;
                                   letter-spacing: 6px; display: inline-block; box-shadow: 0 4px 12px rgba(79, 70, 229, 0.25);">
                            %s
                        </div>

                        <p style="font-size: 13px; color: #DC2626; margin: 15px 0 20px 0; font-weight: 500;">
                            ⚠️ Mã có hiệu lực trong vòng 5 phút. Tuyệt đối không chia sẻ mã này cho ai.
                        </p>

                        <hr style="border: none; border-top: 1px solid #E2E8F0; margin: 20px 0;" />

                        <p style="font-size: 12px; color: #94A3B8; margin: 0; line-height: 1.5;">
                            Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email. Tài khoản của bạn vẫn được bảo mật an toàn.
                        </p>
                    </div>
                    """
                    .formatted(code);

            helper.setText(htmlContent, true);
            helper.setFrom(fromEmail);

            mailSender.send(mimeMessage);
        } catch (Exception e) {
            log.error("Failed to send forgot-password email to {}: {}", toEmail, e.getMessage(), e);
        }
    }

}
