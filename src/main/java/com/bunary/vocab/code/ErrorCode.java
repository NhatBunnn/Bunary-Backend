package com.bunary.vocab.code;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum ErrorCode {
    // Common
    ID_NOT_FOUND(404, "ID_NOT_FOUND", "not found with id"),
    NOT_FOUND(404, "NOT_FOUND", "not found"),
    ALREADY_EXISTS(409, "ALREADY_EXISTS", "already exists"),
    FORBIDDEN(403, "FORBIDDEN", "access denied"),
    BAD_REQUEST(400, "BAD_REQUEST", "invalid request data"),
    INVALID_REQUEST(400, "INVALID_REQUEST", "Invalid request parameters"),
    INTERNAL_SERVER_ERROR(500, "INTERNAL_SERVER_ERROR", "internal server error"),

    // User
    USER_NOT_FOUND(404, "USER_NOT_FOUND", "User not found"),
    USER_NOT_VERIFIED(403, "AUTH_NOT_VERIFIED", "Account not verified"),
    USER_ALREADY_VERIFIED(409, "USER_ALREADY_VERIFIED", "Account is already verified"),

    // Friendship
    FRIENDSHIP_NOT_FOUND(404, "FRIENDSHIP_NOT_FOUND", "Friendship not found"),
    FRIENDSHIP_ALREADY_EXISTS(409, "FRIENDSHIP_ALREADY_EXISTS", "Friendship already exists"),
    FRIENDSHIP_NOT_PENDING(400, "FRIENDSHIP_NOT_PENDING", "Friendship is not pending"),
    FRIEND_REQUEST_ALREADY_EXISTS(409, "RIEND_REQUEST_ALREADY_EXISTS", "Friend request already exists"),

    // Auth
    AUTH_INVALID(401, "AUTH_INVALID", "Invalid authentication"),
    AUTH_EXPIRED(401, "AUTH_EXPIRED", "Authentication expired"),
    AUTH_SESSION_INVALID(401, "AUTH_SESSION_INVALID", "Invalid session"),
    AUTH_SESSION_EXPIRED(401, "AUTH_SESSION_EXPIRED", "Session expired"),

    // Collection
    COLLECTION_NAME_NOT_BLANK(400, "COLLECTION__NAME_NOT_BLANK", "Tên bộ sưu tập không được để trống"),
    COLLECTION_NAME_TOO_LONG(400, "COLLECTION_NAME_TOO_LONG", "Tên bộ sưu tập không được vượt quá 100 ký tự"),
    COLLECTION_NOT_FOUND(404, "COLLECTION_NOT_FOUND", "Collection not found"),

    // Rating
    RATING_NOT_FOUND(404, "RATING_NOT_FOUND", "Rating not found"),
    RATING_ALREADY_EXISTS(409, "RATING_ALREADY_EXISTS", "User has already rated this wordset"),

    // Follow
    CANNOT_FOLLOW_YOURSELF(400, "CANNOT_FOLLOW_YOURSELF", "You cannot follow yourself"),

    // Post
    POST_NOT_FOUND(404, "POST_NOT_FOUND", "Post not found"),
    POST_MAX_3_IMAGES_EXCEEDED(400, "POST_MAX_IMAGES_EXCEEDED", "A post can have at most 3 images"),

    // Cloudinary / Media
    UPLOAD_FAILED(500, "UPLOAD_FAILED", "Upload failed"),
    INVALID_IMAGE_FILE(400, "INVALID_IMAGE_FILE", "File tải lên không phải là hình ảnh hợp lệ"),
    IMAGE_TOO_LARGE(400, "IMAGE_TOO_LARGE", "Dung lượng hình ảnh vượt quá giới hạn cho phép"),
    IMAGE_DIMENSIONS_EXCEEDED(400, "IMAGE_DIMENSIONS_EXCEEDED", "Kích thước hình ảnh vượt quá giới hạn cho phép"),
    IMAGE_PROCESSING_FAILED(500, "IMAGE_PROCESSING_FAILED", "Không thể xử lý hình ảnh"),
    MEDIA_NOT_FOUND(404, "MEDIA_NOT_FOUND", "Không tìm thấy hình ảnh"),

    // Otp
    OTP_LOCKED(429, "OTP_LOCKED", "Too many verification attempts"),
    OTP_NOT_FOUND(404, "OTP_NOT_FOUND", "Otp not found"),
    OTP_INVALID(401, "OTP_INVALID", "Otp is invalid"),
    OTP_EXPIRED(401, "OTP_EXPIRED", "Otp is expired"),
    OTP_USED(400, "OTP_USED", "Otp is used"),
    OTP_RESEND_TOO_SOON(429, "OTP_RESEND_TOO_SOON", "Please wait 30 seconds before resending the OTP"),

    // Email
    EMAIL_EXISTS(409, "EMAIL_EXISTS", "Email already exists"),
    EMAIL_INVALID(400, "EMAIL_INVALID", "Email format is invalid"),
    EMAIL_CODE_INVALID(401, "EMAIL_CODE_INVALID", "Email verification code is invalid"),
    EMAIL_CODE_EXPIRED(401, "EMAIL_CODE_EXPIRED", "Email verification code expired"),
    EMAIL_CODE_ATTEMPTS_EXCEEDED(429, "EMAIL_CODE_ATTEMPTS_EXCEEDED", "Too many verification attempts"),
    EMAIL_CODE_USED(400, "EMAIL_CODE_USED", "Email verification code already used"),
    EMAIL_SEND_FAILED(500, "EMAIL_SEND_FAILED", "Failed to send email"),
    EMAIL_CODE_NOT_FOUND(404, "EMAIL_CODE_NOT_FOUND", "Email verification code not found"),

    // Password
    PASSWORD_NOT_MATCH(400, "PASSWORD_NOT_MATCH", "Password confirmation does not match"),
    PASSWORD_TOO_SHORT(400, "PASSWORD_TOO_SHORT", "Password must be at least 6 characters"),
    ACCOUNT_OAUTH_CANNOT_RESET(400, "ACCOUNT_OAUTH_CANNOT_RESET", "Google accounts cannot reset password this way"),

    // AI & Quota
    AI_USAGE_EXHAUSTED(429, "AI_USAGE_EXHAUSTED", "Bạn đã hết lượt sử dụng AI hôm nay. Hãy nâng cấp thêm AI Credits!"),
    INSUFFICIENT_CRYSTAL(400, "INSUFFICIENT_CRYSTAL", "Bạn không đủ Tinh thể để mua gói Credit này!"),
    AI_QUEUE_FULL(429, "AI_QUEUE_FULL", "Hệ thống AI đang quá tải, vui lòng thử lại sau ít phút!"),
    AI_USER_QUEUE_LIMIT(429, "AI_USER_QUEUE_LIMIT", "Bạn đang có yêu cầu AI chờ xử lý, vui lòng đợi hoàn tất!"),
    AI_TICKET_NOT_FOUND(404, "AI_TICKET_NOT_FOUND", "Không tìm thấy yêu cầu AI hoặc yêu cầu đã hết hạn!"),

    // WordSet Moderation
    WORDSET_MODERATION_INVALID(400, "WORDSET_MODERATION_INVALID", "Bộ từ vựng chưa đạt yêu cầu kiểm duyệt cơ bản!"),
    WORDSET_RESUBMIT_COOLDOWN(429, "WORDSET_RESUBMIT_COOLDOWN", "Vui lòng đợi 30 giây trước khi gửi duyệt lại!"),
    WORDSET_MODERATION_NOT_ALLOWED(400, "WORDSET_MODERATION_NOT_ALLOWED",
            "Bộ từ vựng hiện không ở trạng thái có thể gửi duyệt lại!");

    private final int code;
    private final String errorCode;
    private final String message;
}
