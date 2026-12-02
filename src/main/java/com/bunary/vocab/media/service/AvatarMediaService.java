package com.bunary.vocab.media.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.common.model.enums.StatusEnum;
import com.bunary.vocab.media.dto.ProcessedImage;
import com.bunary.vocab.media.model.enums.MediaUsageType;
import com.bunary.vocab.media.model.enums.MediaVisibility;
import com.bunary.vocab.media.model.enums.StorageProvider;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.profile.model.Profile;
import com.bunary.vocab.post.model.Media;
import com.bunary.vocab.post.model.enums.MediaTargetType;
import com.bunary.vocab.post.model.enums.MediaType;
import com.bunary.vocab.post.repository.MediaRepo;
import com.bunary.vocab.media.service.impl.CloudinaryService;
import com.bunary.vocab.media.service.impl.CloudinaryService.CloudinaryUploadResult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvatarMediaService {

    private static final String AVATAR_FOLDER_PREFIX = "avatars/";
    private static final String BANNER_FOLDER_PREFIX = "banners/";

    private final ImageProcessingService imageProcessingService;
    private final CloudinaryService cloudinaryService;
    private final MediaRepo mediaRepo;

    /**
     * Validates, optimizes (WebP, <= 512x512, EXIF stripped), uploads a new avatar to Cloudinary
     * under avatars/{userId}/, records metadata in `medias`, and cleans up the previous avatar.
     */
    public String replaceUserAvatar(User user, MultipartFile avatarFile) {
        String secureUrl = replaceUserMedia(user.getId(), avatarFile, MediaUsageType.AVATAR, AVATAR_FOLDER_PREFIX);
        user.setAvatar(secureUrl);
        return secureUrl;
    }

    /**
     * Validates, optimizes (WebP, <= 512x512, EXIF stripped), uploads a new banner to Cloudinary
     * under banners/{userId}/, records metadata in `medias`, and cleans up the previous banner.
     */
    public String replaceUserBanner(Profile profile, UUID userId, MultipartFile bannerFile) {
        String secureUrl = replaceUserMedia(userId, bannerFile, MediaUsageType.BANNER, BANNER_FOLDER_PREFIX);
        profile.setBanner(secureUrl);
        return secureUrl;
    }

    private String replaceUserMedia(UUID userId, MultipartFile file, MediaUsageType usageType, String folderPrefix) {
        ProcessedImage processed = imageProcessingService.validateAndProcess(file, usageType);

        String folder = folderPrefix + userId;
        String fileId = UUID.randomUUID().toString();
        CloudinaryUploadResult uploadResult = cloudinaryService.uploadImageBytes(
                processed.bytes(),
                folder,
                fileId
        );

        List<Media> previousMedias = mediaRepo.findByOwnerIdAndUsageTypeAndStatus(
                userId,
                usageType,
                StatusEnum.ACTIVE
        );

        try {
            for (Media oldMedia : previousMedias) {
                oldMedia.setStatus(StatusEnum.DELETED);
                oldMedia.setPendingCloudDelete(true);
            }
            if (!previousMedias.isEmpty()) {
                mediaRepo.saveAll(previousMedias);
            }

            Media newMedia = Media.builder()
                    .ownerId(userId)
                    .targetType(MediaTargetType.USER)
                    .mediaType(MediaType.IMAGE)
                    .provider(StorageProvider.CLOUDINARY)
                    .usageType(usageType)
                    .visibility(MediaVisibility.PUBLIC)
                    .storageKey(uploadResult.publicId())
                    .url(uploadResult.secureUrl())
                    .mimeType(processed.mimeType())
                    .sizeBytes(processed.sizeBytes())
                    .width(processed.width())
                    .height(processed.height())
                    .pendingCloudDelete(false)
                    .build();

            mediaRepo.save(newMedia);
        } catch (RuntimeException ex) {
            cloudinaryService.deleteImage(uploadResult.publicId());
            throw ex;
        }

        deleteOldAvatarsFromCloud(previousMedias);
        return uploadResult.secureUrl();
    }

    private void deleteOldAvatarsFromCloud(List<Media> oldAvatars) {
        for (Media oldMedia : oldAvatars) {
            boolean deleted = cloudinaryService.deleteImage(oldMedia.getStorageKey());
            if (deleted) {
                oldMedia.setPendingCloudDelete(false);
                mediaRepo.save(oldMedia);
            } else {
                log.warn("Queued old avatar mediaId={} publicId={} for retry cleanup",
                        oldMedia.getId(), oldMedia.getStorageKey());
            }
        }
    }
}
