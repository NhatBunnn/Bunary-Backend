package com.bunary.vocab.media.scheduler;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.bunary.vocab.media.model.enums.StorageProvider;
import com.bunary.vocab.media.service.CloudflareR2Service;
import com.bunary.vocab.post.model.Media;
import com.bunary.vocab.post.repository.MediaRepo;
import com.bunary.vocab.service.CloudinaryService.CloudinaryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class MediaCleanupScheduler {

    private final MediaRepo mediaRepo;
    private final CloudinaryService cloudinaryService;
    private final CloudflareR2Service cloudflareR2Service;

    /**
     * Retries cloud deletion for media records that failed immediate deletion
     * so DB and cloud storage remain consistent without orphan files.
     */
    @Scheduled(fixedDelay = 300_000)
    public void cleanupPendingCloudDeletes() {
        List<Media> pending = mediaRepo.findByPendingCloudDeleteTrue();
        if (pending.isEmpty()) {
            return;
        }

        for (Media media : pending) {
            boolean deleted = false;
            if (media.getProvider() == StorageProvider.CLOUDINARY) {
                deleted = cloudinaryService.deleteImage(media.getStorageKey());
            } else if (media.getProvider() == StorageProvider.CLOUDFLARE_R2) {
                deleted = cloudflareR2Service.deleteObject(media.getStorageKey());
            }
            if (deleted) {
                media.setPendingCloudDelete(false);
                mediaRepo.save(media);
                log.info("Cleaned up pending cloud asset mediaId={} key={}", media.getId(), media.getStorageKey());
            }
        }
    }
}

