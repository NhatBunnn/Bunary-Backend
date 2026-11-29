package com.bunary.vocab.service.CloudinaryService;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@AllArgsConstructor
public class CloudinaryService {
    private final Cloudinary cloudinary;

    public record CloudinaryUploadResult(String publicId, String secureUrl) {
    }

    public String uploadFile(MultipartFile file) {
        try {
            Map<?, ?> uploadResult = cloudinary.uploader()
                    .upload(file.getBytes(), ObjectUtils.emptyMap());
            return uploadResult.get("secure_url").toString();
        } catch (IOException e) {
            throw new ApiException(ErrorCode.UPLOAD_FAILED);
        }
    }

    public String uploadBytes(byte[] bytes, String folder) {
        try {
            Map<?, ?> uploadResult = cloudinary.uploader().upload(
                    bytes,
                    ObjectUtils.asMap("folder", folder, "resource_type", "image")
            );
            return uploadResult.get("secure_url").toString();
        } catch (IOException e) {
            throw new ApiException(ErrorCode.UPLOAD_FAILED);
        }
    }

    /**
     * Uploads processed image bytes to a specific Cloudinary folder with a deterministic publicId.
     * Cloudinary automatically creates the folder path if it does not yet exist.
     */
    public CloudinaryUploadResult uploadImageBytes(byte[] bytes, String folder, String publicId) {
        try {
            Map<?, ?> uploadResult = cloudinary.uploader().upload(
                    bytes,
                    ObjectUtils.asMap(
                            "folder", folder,
                            "public_id", publicId,
                            "resource_type", "image",
                            "overwrite", true
                    )
            );
            return new CloudinaryUploadResult(
                    uploadResult.get("public_id").toString(),
                    uploadResult.get("secure_url").toString()
            );
        } catch (IOException e) {
            log.error("Cloudinary upload failed for folder={} publicId={}", folder, publicId, e);
            throw new ApiException(ErrorCode.UPLOAD_FAILED);
        }
    }

    /**
     * Deletes an image asset from Cloudinary by its publicId.
     * Returns true if deleted or already absent on Cloudinary.
     */
    public boolean deleteImage(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return true;
        }
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap("resource_type", "image", "invalidate", true)
            );
            Object status = result.get("result");
            return "ok".equals(status) || "not found".equals(status);
        } catch (Exception e) {
            log.warn("Failed to delete Cloudinary asset publicId={}: {}", publicId, e.getMessage());
            return false;
        }
    }

    public List<String> uploadFiles(List<MultipartFile> files) {
        return files.stream()
                .map((file) -> this.uploadFile(file))
                .toList();
    }
}
