package com.bunary.vocab.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestCookieException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.common.dto.FailureResponseDTO;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<FailureResponseDTO> handleValidationException(MethodArgumentNotValidException ex) {
        String errorCode = ex.getBindingResult().getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Invalid input");

        FailureResponseDTO response = new FailureResponseDTO();
        response.setStatusCode(400);
        response.setErrorCode(errorCode);

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<FailureResponseDTO> handleAccessDenied(AccessDeniedException ex) {
        FailureResponseDTO response = new FailureResponseDTO();
        response.setStatusCode(403);
        response.setErrorCode("ACCESS_DENIED");
        response.setMessage("You do not have permission to access this resource.");

        ex.printStackTrace();

        return ResponseEntity.status(403).body(response);
    }

    @ExceptionHandler(MissingRequestCookieException.class)
    public ResponseEntity<FailureResponseDTO> handleMissingCookie(MissingRequestCookieException ex) {
        FailureResponseDTO response = new FailureResponseDTO();
        response.setStatusCode(ErrorCode.AUTH_SESSION_INVALID.getCode());
        response.setErrorCode(ErrorCode.AUTH_SESSION_INVALID.getErrorCode());
        response.setMessage(ErrorCode.AUTH_SESSION_INVALID.getMessage());
        return ResponseEntity.status(ErrorCode.AUTH_SESSION_INVALID.getCode()).body(response);
    }

    @ExceptionHandler(JwtException.class)
    public ResponseEntity<FailureResponseDTO> handleJwtException(JwtException ex) {
        FailureResponseDTO response = new FailureResponseDTO();
        response.setStatusCode(ErrorCode.AUTH_SESSION_EXPIRED.getCode());
        response.setErrorCode(ErrorCode.AUTH_SESSION_EXPIRED.getErrorCode());
        response.setMessage(ErrorCode.AUTH_SESSION_EXPIRED.getMessage());
        return ResponseEntity.status(ErrorCode.AUTH_SESSION_EXPIRED.getCode()).body(response);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<FailureResponseDTO> handleApiException(ApiException ex) {
        FailureResponseDTO response = new FailureResponseDTO();
        response.setStatusCode(ex.getStatusCode());
        response.setErrorCode(ex.getErrorCode());
        response.setMessage(ex.getMessage());
        return ResponseEntity.status(ex.getStatusCode()).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleOtherExceptions(Exception ex) {
        // Vấn đề là những lỗi phát sinh tự động này sẽ để lộ thông tin nhạy cảm
        // => nên hash thông tin 500 + in lỗi ra console cho dev biết!
        ex.printStackTrace();

        FailureResponseDTO response = new FailureResponseDTO();
        response.setStatusCode(500);
        response.setErrorCode("INTERNAL_ERROR");
        response.setMessage(ex.getMessage() != null ? ex.getMessage() : "Lỗi xử lý máy chủ nội bộ");
        return ResponseEntity.status(500).body(response);
    }

}
