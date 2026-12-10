package com.bunary.vocab.bunsnap.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.bunsnap.dto.response.BunSnapFriendDTO;
import com.bunary.vocab.bunsnap.dto.response.BunSnapResDTO;
import com.bunary.vocab.bunsnap.model.BunSnap;
import com.bunary.vocab.bunsnap.model.BunSnapReaction;
import com.bunary.vocab.bunsnap.model.BunSnapReply;
import com.bunary.vocab.bunsnap.repository.BunSnapReactionRepo;
import com.bunary.vocab.bunsnap.repository.BunSnapRepo;
import com.bunary.vocab.bunsnap.repository.BunSnapReplyRepo;
import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.common.model.enums.StatusEnum;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.media.dto.ProcessedImage;
import com.bunary.vocab.media.model.enums.MediaUsageType;
import com.bunary.vocab.media.model.enums.MediaVisibility;
import com.bunary.vocab.media.model.enums.StorageProvider;
import com.bunary.vocab.media.service.CloudflareR2Service;
import com.bunary.vocab.media.service.CloudflareR2Service.R2UploadResult;
import com.bunary.vocab.media.service.ImageProcessingService;
import com.bunary.vocab.notification.dto.param.NotificationParam;
import com.bunary.vocab.notification.model.enums.NotificationType;
import com.bunary.vocab.notification.model.enums.TargetType;
import com.bunary.vocab.notification.service.INotificationSvc;
import com.bunary.vocab.user.dto.event.ActorEventDTO;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.post.model.Media;
import com.bunary.vocab.post.model.enums.MediaTargetType;
import com.bunary.vocab.post.model.enums.MediaType;
import com.bunary.vocab.post.repository.MediaRepo;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.model.Friendship;
import com.bunary.vocab.user.repository.FriendshipRepo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BunSnapService {

    private static final String BUNSNAP_R2_PREFIX = "BunSnap/";
    private static final Set<String> ALLOWED_EMOJIS = Set.of("❤️", "🔥", "😂", "😍", "👏");

    private final BunSnapRepo bunSnapRepo;
    private final BunSnapReactionRepo reactionRepo;
    private final BunSnapReplyRepo replyRepo;
    private final FriendshipRepo friendshipRepo;
    private final UserRepository userRepository;
    private final MediaRepo mediaRepo;
    private final ImageProcessingService imageProcessingService;
    private final CloudflareR2Service cloudflareR2Service;
    private final SecurityUtil securityUtil;
    private final INotificationSvc notificationSvc;

    private User getCurrentUser() {
        UUID userId = securityUtil.getCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
    }

    private List<User> getAcceptedFriendUsers(UUID currentUserId) {
        List<Friendship> friendships = friendshipRepo.findAllAcceptedByUserId(currentUserId);
        List<User> friends = new ArrayList<>();
        for (Friendship f : friendships) {
            User friend = f.getRequester().getId().equals(currentUserId) ? f.getAddressee() : f.getRequester();
            friends.add(friend);
        }
        return friends;
    }

    @Transactional
    public BunSnapResDTO createSnap(MultipartFile image, String caption, String tag) {
        User currentUser = getCurrentUser();
        ProcessedImage processed = imageProcessingService.validateAndProcess(image, MediaUsageType.BUN_SNAP);

        String storageKey = BUNSNAP_R2_PREFIX + currentUser.getId() + "/" + UUID.randomUUID() + ".webp";
        R2UploadResult uploadResult = cloudflareR2Service.uploadBytes(
                processed.bytes(),
                storageKey,
                processed.mimeType());

        try {
            Media media = Media.builder()
                    .ownerId(currentUser.getId())
                    .targetType(MediaTargetType.BUN_SNAP)
                    .mediaType(MediaType.IMAGE)
                    .provider(StorageProvider.CLOUDFLARE_R2)
                    .usageType(MediaUsageType.BUN_SNAP)
                    .visibility(MediaVisibility.PUBLIC)
                    .storageKey(uploadResult.storageKey())
                    .url(uploadResult.publicUrl())
                    .mimeType(processed.mimeType())
                    .sizeBytes(processed.sizeBytes())
                    .width(processed.width())
                    .height(processed.height())
                    .pendingCloudDelete(false)
                    .build();

            Media savedMedia = mediaRepo.save(media);

            String cleanCaption = caption != null ? caption.trim() : "";
            if (cleanCaption.length() > 200) {
                cleanCaption = cleanCaption.substring(0, 200);
            }

            BunSnap snap = BunSnap.builder()
                    .author(currentUser)
                    .media(savedMedia)
                    .imageUrl(uploadResult.publicUrl())
                    .caption(cleanCaption)
                    .tag(tag != null && !tag.isBlank() ? tag.trim() : "BunSnap")
                    .build();

            BunSnap savedSnap = bunSnapRepo.save(snap);
            savedMedia.setTargetId(savedSnap.getId());
            mediaRepo.save(savedMedia);

            return toDto(savedSnap, currentUser.getId(), List.of(), List.of());
        } catch (RuntimeException ex) {
            cloudflareR2Service.deleteObject(uploadResult.storageKey());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public Page<BunSnapResDTO> getFeed(UUID friendId, Pageable pageable) {
        UUID currentUserId = securityUtil.getCurrentUser().map(UUID::fromString).orElse(null);

        Page<BunSnap> snapPage = (friendId != null)
                ? bunSnapRepo.findFeedByAuthors(Set.of(friendId), StatusEnum.ACTIVE, pageable)
                : bunSnapRepo.findPublicFeed(StatusEnum.ACTIVE, pageable);
        if (snapPage.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        List<Long> snapIds = snapPage.getContent().stream().map(BunSnap::getId).toList();
        Map<Long, List<BunSnapReaction>> reactionsBySnap = reactionRepo.findBySnapIdIn(snapIds).stream()
                .collect(Collectors.groupingBy(r -> r.getSnap().getId()));
        Map<Long, List<BunSnapReply>> repliesBySnap = replyRepo.findBySnapIdInOrderByCreatedAtAsc(snapIds).stream()
                .collect(Collectors.groupingBy(r -> r.getSnap().getId()));

        List<BunSnapResDTO> dtos = snapPage.getContent().stream()
                .map(s -> toDto(
                        s,
                        currentUserId,
                        reactionsBySnap.getOrDefault(s.getId(), Collections.emptyList()),
                        repliesBySnap.getOrDefault(s.getId(), Collections.emptyList())))
                .toList();

        return new PageImpl<>(dtos, pageable, snapPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<BunSnapFriendDTO> getFriends() {
        UUID currentUserId = securityUtil.getCurrentUserId();
        List<User> friends = getAcceptedFriendUsers(currentUserId);

        return friends.stream()
                .map(friend -> {
                    Optional<BunSnap> latest = bunSnapRepo.findTopByAuthorIdAndStatusOrderByCreatedAtDesc(
                            friend.getId(), StatusEnum.ACTIVE);
                    return BunSnapFriendDTO.builder()
                            .id(friend.getId())
                            .name(friend.getFullName())
                            .avatar(friend.getAvatar())
                            .lastSnapAt(latest.map(BunSnap::getCreatedAt).orElse(null))
                            .build();
                })
                .toList();
    }

    @Transactional
    public BunSnapResDTO reactToSnap(Long snapId, String emoji) {
        if (!ALLOWED_EMOJIS.contains(emoji)) {
            throw new ApiException(ErrorCode.BAD_REQUEST, "Emoji không hợp lệ");
        }

        User currentUser = getCurrentUser();
        BunSnap snap = getAccessibleSnap(snapId);

        Optional<BunSnapReaction> existing = reactionRepo.findBySnapIdAndUserId(snapId, currentUser.getId());
        if (existing.isPresent()) {
            BunSnapReaction react = existing.get();
            if (react.getEmoji().equals(emoji)) {
                reactionRepo.delete(react);
            } else {
                react.setEmoji(emoji);
                reactionRepo.save(react);
            }
        } else {
            reactionRepo.save(BunSnapReaction.builder()
                    .snap(snap)
                    .user(currentUser)
                    .emoji(emoji)
                    .build());
        }

        List<BunSnapReaction> reactions = reactionRepo.findBySnapIdIn(List.of(snapId));
        List<BunSnapReply> replies = replyRepo.findBySnapIdInOrderByCreatedAtAsc(List.of(snapId));
        return toDto(snap, currentUser.getId(), reactions, replies);
    }

    @Transactional
    public BunSnapResDTO replyToSnap(Long snapId, String content) {
        User currentUser = getCurrentUser();
        BunSnap snap = getAccessibleSnap(snapId);
        String cleanContent = content.trim();

        replyRepo.save(BunSnapReply.builder()
                .snap(snap)
                .user(currentUser)
                .content(cleanContent)
                .build());

        notifySnapAuthorOnComment(snap, currentUser, cleanContent);

        List<BunSnapReaction> reactions = reactionRepo.findBySnapIdIn(List.of(snapId));
        List<BunSnapReply> replies = replyRepo.findBySnapIdInOrderByCreatedAtAsc(List.of(snapId));
        return toDto(snap, currentUser.getId(), reactions, replies);
    }

    private void notifySnapAuthorOnComment(BunSnap snap, User commenter, String content) {
        UUID authorId = snap.getAuthor().getId();
        if (authorId.equals(commenter.getId())) {
            return;
        }

        try {
            String preview = content.length() > 60 ? content.substring(0, 60) + "..." : content;
            String safePreview = preview
                    .replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;");

            ActorEventDTO actor = ActorEventDTO.builder()
                    .id(commenter.getId())
                    .fullName(commenter.getFullName())
                    .avatar(commenter.getAvatar())
                    .username(commenter.getUsername())
                    .build();

            NotificationParam param = NotificationParam.builder()
                    .actor(actor)
                    .receiverId(authorId)
                    .type(NotificationType.COMMENT)
                    .targetType(TargetType.BUN_SNAP)
                    .targetId(String.valueOf(snap.getId()))
                    .title("Bình luận mới trên BunSnap")
                    .message("đã bình luận về BunSnap của bạn: \"" + safePreview + "\"")
                    .build();

            notificationSvc.notifyUser(param);
        } catch (Exception e) {
            log.warn("Failed to send BunSnap comment notification for snap {}: {}", snap.getId(), e.getMessage());
        }
    }

    @Transactional
    public void deleteSnap(Long snapId) {
        UUID currentUserId = securityUtil.getCurrentUserId();
        BunSnap snap = bunSnapRepo.findByIdAndStatus(snapId, StatusEnum.ACTIVE)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Không tìm thấy BunSnap"));

        if (!snap.getAuthor().getId().equals(currentUserId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }

        snap.setStatus(StatusEnum.DELETED);
        bunSnapRepo.save(snap);

        Media media = snap.getMedia();
        if (media != null) {
            media.setStatus(StatusEnum.DELETED);
            boolean deleted = cloudflareR2Service.deleteObject(media.getStorageKey());
            media.setPendingCloudDelete(!deleted);
            mediaRepo.save(media);
        }
    }

    private BunSnap getAccessibleSnap(Long snapId) {
        return bunSnapRepo.findByIdAndStatus(snapId, StatusEnum.ACTIVE)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Không tìm thấy BunSnap"));
    }

    private BunSnapResDTO toDto(
            BunSnap snap,
            UUID currentUserId,
            List<BunSnapReaction> reactions,
            List<BunSnapReply> replies) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String emoji : List.of("❤️", "🔥", "😂", "😍", "👏")) {
            counts.put(emoji, 0L);
        }

        String myReaction = null;
        for (BunSnapReaction r : reactions) {
            counts.merge(r.getEmoji(), 1L, Long::sum);
            if (r.getUser().getId().equals(currentUserId)) {
                myReaction = r.getEmoji();
            }
        }

        List<BunSnapResDTO.CommentItem> comments = replies.stream()
                .map(rp -> BunSnapResDTO.CommentItem.builder()
                        .id(rp.getId())
                        .userId(rp.getUser().getId())
                        .user(rp.getUser().getFullName())
                        .text(rp.getContent())
                        .createdAt(rp.getCreatedAt())
                        .build())
                .toList();

        return BunSnapResDTO.builder()
                .id(snap.getId())
                .authorId(snap.getAuthor().getId())
                .authorName(snap.getAuthor().getFullName())
                .authorAvatar(snap.getAuthor().getAvatar())
                .imageUrl(snap.getImageUrl())
                .caption(snap.getCaption())
                .tag(snap.getTag())
                .createdAt(snap.getCreatedAt())
                .reactions(counts)
                .myReaction(myReaction)
                .comments(comments)
                .build();
    }
}
