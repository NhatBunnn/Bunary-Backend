package com.bunary.vocab.auth.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.http.*;

import java.io.IOException;

import com.bunary.vocab.auth.service.IOtpSvc;
import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.auth.dto.response.AuthResponseDTO;
import com.bunary.vocab.auth.dto.response.OtpResponseDTO;
import com.bunary.vocab.auth.dto.response.VerifyCodeReponseDTO;
import com.bunary.vocab.auth.dto.request.ForgotPasswordRequestDTO;
import com.bunary.vocab.auth.dto.request.ResetPasswordRequestDTO;
import com.bunary.vocab.user.dto.request.UserRequestDTO;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.auth.service.IVerifyCodeService;
import com.bunary.vocab.auth.service.IAuthService;

import jakarta.servlet.http.HttpServletResponse;

@RequestMapping("/api/v1/auth")
@RestController
public class AuthController {
        @Autowired
        private IAuthService authService;

        @Autowired
        private IVerifyCodeService verifyCodeService;

        @Autowired
        private IOtpSvc otpSvc;

        @Value("${spring.security.oauth2.client.registration.google.client-id}")
        private String clientId;

        @Value("${spring.security.oauth2.client.registration.google.client-secret}")
        private String clientSecret;

        @Value("${spring.security.oauth2.client.registration.google.redirect-uri}")
        private String redirectUri;

        @PostMapping("/register")
        public ResponseEntity<SuccessReponseDTO<Boolean>> register(@RequestBody UserRequestDTO user) throws Exception {
                boolean result = authService.register(user);
                return ResponseEntity.ok(
                                SuccessReponseDTO.<Boolean>builder()
                                                .statusCode(200)
                                                .message("Registered successfully")
                                                .data(result)
                                                .build());
        }

        @PostMapping("/verify-email")
        public ResponseEntity<SuccessReponseDTO<AuthResponseDTO>> verifyCode(
                        @RequestBody OtpResponseDTO otpResponse) {
                AuthResponseDTO result = this.otpSvc.verifyOtp(otpResponse);

                return ResponseEntity.ok()
                                .header("Set-Cookie", result.getResponseCookie().toString())
                                .body(SuccessReponseDTO.<AuthResponseDTO>builder()
                                                .statusCode(200)
                                                .message("Email verification successful")
                                                .data(result)
                                                .build());
        }

        @PostMapping("/send-otp")
        public ResponseEntity<SuccessReponseDTO<Boolean>> resendCode(@RequestBody UserRequestDTO userReq) {
                this.otpSvc.sendOtp(userReq.getEmail());

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.<Boolean>builder()
                                                .statusCode(200)
                                                .message("Code sent successfully")
                                                .data(true)
                                                .build());
        }

        @PostMapping("/login")
        public ResponseEntity<?> Login(@RequestBody UserRequestDTO user) throws Exception {
                AuthResponseDTO result = this.authService.Login(user);

                return ResponseEntity.ok()
                                .header("Set-Cookie", result.getResponseCookie().toString())
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Logged in successfully")
                                                .data(result)
                                                .build());
        }

        @GetMapping("/oauth2/google")
        public String redirectToGoogle() {
                String url = "https://accounts.google.com/o/oauth2/v2/auth"
                                + "?client_id=" + clientId
                                + "&redirect_uri=" + redirectUri
                                + "&response_type=code"
                                + "&scope=email%20profile"
                                + "&access_type=offline"
                                + "&prompt=consent";

                return url;
        }

        @GetMapping("/oauth2/google/callback")
        public void authenticateWithGoogle(@RequestParam("code") String code, HttpServletResponse response)
                        throws IOException {
                try {
                        AuthResponseDTO result = this.authService.authenticateWithGoogle(code);

                        response.addHeader("Set-Cookie", result.getResponseCookie().toString());
                        response.sendRedirect("/oauth2/success.html?accessToken=" + result.getAccessToken());
                } catch (ApiException e) {
                        response.sendRedirect("/oauth2/error.html?code=" + e.getErrorCode());
                }

        }

        @GetMapping("/refresh-Token")
        public ResponseEntity<?> RefreshAccessToken(
                        @CookieValue(name = "refresh_token", required = false) String refreshToken)
                        throws Exception {
                AuthResponseDTO result = this.authService.RefreshAccessToken(refreshToken);

                ResponseEntity.BodyBuilder responseBuilder = ResponseEntity.ok();
                if (result.getResponseCookie() != null) {
                        responseBuilder.header("Set-Cookie", result.getResponseCookie().toString());
                }

                return responseBuilder.body(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Token created successfully")
                                .data(result)
                                .build());
        }

        @GetMapping("/logout")
        public ResponseEntity<?> Logout(
                        @CookieValue(name = "refresh_token", required = false) String refreshToken)
                        throws Exception {
                AuthResponseDTO result = this.authService.Logout(refreshToken);

                return ResponseEntity.ok()
                                .header("Set-Cookie", result.getResponseCookie().toString())
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Logged out successfully")
                                                .data(result)
                                                .build());
        }

        @PostMapping("/forgot-password/send-otp")
        public ResponseEntity<SuccessReponseDTO<Boolean>> forgotPasswordSendOtp(
                        @RequestBody ForgotPasswordRequestDTO request) {
                this.authService.forgotPasswordSendOtp(request.getEmail());

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.<Boolean>builder()
                                                .statusCode(200)
                                                .message("Mã xác thực đã được gửi về email")
                                                .data(true)
                                                .build());
        }

        @PostMapping("/forgot-password/reset")
        public ResponseEntity<SuccessReponseDTO<Boolean>> resetPassword(
                        @RequestBody ResetPasswordRequestDTO request) {
                this.authService.resetPassword(request);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.<Boolean>builder()
                                                .statusCode(200)
                                                .message("Đặt lại mật khẩu thành công")
                                                .data(true)
                                                .build());
        }
}
