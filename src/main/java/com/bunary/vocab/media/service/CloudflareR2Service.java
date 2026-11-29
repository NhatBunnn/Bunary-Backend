package com.bunary.vocab.media.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Slf4j
@Service
public class CloudflareR2Service {

    private final S3Client r2Client;

    @Value("${r2.bucket:bunary}")
    private String bucket;

    @Value("${r2.public-url:}")
    private String publicUrl;

    public CloudflareR2Service(@Autowired(required = false) @Nullable S3Client r2Client) {
        this.r2Client = r2Client;
    }

    public record R2UploadResult(String storageKey, String publicUrl) {
    }

    /**
     * Uploads processed image bytes to Cloudflare R2 under the given key (e.g. BunSnap/{userId}/{uuid}.webp).
     */
    public R2UploadResult uploadBytes(byte[] bytes, String storageKey, String mimeType) {
        if (r2Client == null || publicUrl == null || publicUrl.isBlank()) {
            throw new ApiException(ErrorCode.UPLOAD_FAILED, "Cloudflare R2 chưa được cấu hình");
        }

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(storageKey)
                    .contentType(mimeType != null ? mimeType : "image/webp")
                    .cacheControl("public, max-age=31536000, immutable")
                    .build();

            r2Client.putObject(request, RequestBody.fromBytes(bytes));

            String baseUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
            String normalizedKey = storageKey.startsWith("/") ? storageKey.substring(1) : storageKey;
            return new R2UploadResult(normalizedKey, baseUrl + "/" + normalizedKey);
        } catch (Exception ex) {
            log.error("Failed to upload object to Cloudflare R2 key={}", storageKey, ex);
            throw new ApiException(ErrorCode.UPLOAD_FAILED);
        }
    }

    public boolean deleteObject(String storageKey) {
        if (r2Client == null || storageKey == null || storageKey.isBlank()) {
            return false;
        }
        try {
            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(storageKey)
                    .build();
            r2Client.deleteObject(request);
            return true;
        } catch (Exception ex) {
            log.warn("Failed to delete object from Cloudflare R2 key={}", storageKey, ex);
            return false;
        }
    }
}
