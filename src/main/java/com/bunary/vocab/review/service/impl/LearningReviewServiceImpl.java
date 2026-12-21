package com.bunary.vocab.review.service.impl;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bunary.vocab.notification.dto.response.LegacyNotificationResDTO;
import com.bunary.vocab.review.dto.LearningReviewDTO;
import com.bunary.vocab.review.dto.LearningReviewRequest;
import com.bunary.vocab.review.model.LearningReview;
import com.bunary.vocab.review.model.LearningReviewTargetType;
import com.bunary.vocab.review.repository.LearningReviewRepository;
import com.bunary.vocab.review.service.LearningReviewService;
import com.bunary.vocab.typing.model.TypingLesson;
import com.bunary.vocab.typing.repository.TypingLessonRepository;
import com.bunary.vocab.user.mapper.UserMapper;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.WordSetStat;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.wordset.repository.WordSetStatRepo;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LearningReviewServiceImpl implements LearningReviewService {

    private final LearningReviewRepository reviewRepository;
    private final TypingLessonRepository typingLessonRepository;
    private final WordSetRepository wordSetRepository;
    private final WordSetStatRepo wordSetStatRepo;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final SimpMessagingTemplate messagingTemplate;

    @Override
    @Transactional(readOnly = true)
    public List<LearningReviewDTO> getReviews(
            LearningReviewTargetType targetType,
            Long targetId,
            UUID currentUserId) {
        if (targetType == null || targetId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu targetType hoặc targetId");
        }

        if (targetType == LearningReviewTargetType.TYPING_LESSON) {
            TypingLesson lesson = typingLessonRepository.findById(targetId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài học"));
            boolean isOwner = currentUserId != null && lesson.getOwnerId() != null && lesson.getOwnerId().equals(currentUserId);
            if ("PRIVATE".equalsIgnoreCase(lesson.getVisibility()) && !isOwner) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Không có quyền xem đánh giá của bài riêng tư");
            }
        }

        List<LearningReview> list = reviewRepository
                .findAllByTargetTypeAndTargetIdOrderByCreatedAtDescIdDesc(targetType, targetId);

        Set<UUID> userIds = new HashSet<>();
        list.forEach(r -> userIds.add(r.getUserId()));
        Map<UUID, String> authorNames = resolveAuthorNames(userIds);

        return list.stream()
                .map(r -> toDto(r, currentUserId, authorNames))
                .toList();
    }

    @Override
    @Transactional
    public LearningReviewDTO addOrUpdateReview(UUID userId, LearningReviewRequest req) {
        if (req.getTargetType() == null || req.getTargetId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu targetType hoặc targetId");
        }

        int rating = req.getRating() != null ? req.getRating() : 5;
        if (rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số sao phải từ 1 đến 5");
        }

        String comment = req.getComment() != null ? req.getComment().trim() : "";
        if (comment.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập nội dung bình luận");
        }
        if (comment.length() > 500) {
            comment = comment.substring(0, 500);
        }

        LearningReviewTargetType targetType = req.getTargetType();
        Long targetId = req.getTargetId();
        LearningReview review;

        if (targetType == LearningReviewTargetType.WORDSET) {
            WordSet wordset = wordSetRepository.findByIdWithUser(targetId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy WordSet"));

            review = reviewRepository
                    .findByTargetTypeAndTargetIdAndUserId(LearningReviewTargetType.WORDSET, targetId, userId)
                    .orElseGet(() -> LearningReview.builder()
                            .targetType(LearningReviewTargetType.WORDSET)
                            .targetId(targetId)
                            .userId(userId)
                            .build());
            review.setRating(rating);
            review.setComment(comment);
            review = reviewRepository.save(review);

            recomputeWordSetStat(targetId);
            notifyWordSetOwner(wordset, userId);
        } else if (targetType == LearningReviewTargetType.TYPING_LESSON) {
            TypingLesson lesson = typingLessonRepository.findById(targetId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy bài học"));
            if ("PRIVATE".equalsIgnoreCase(lesson.getVisibility())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không thể đánh giá bài học ở chế độ Private");
            }

            review = reviewRepository.save(LearningReview.builder()
                    .targetType(LearningReviewTargetType.TYPING_LESSON)
                    .targetId(targetId)
                    .userId(userId)
                    .rating(rating)
                    .comment(comment)
                    .build());

            recomputeTypingLessonStat(lesson);
        } else {
            review = reviewRepository.save(LearningReview.builder()
                    .targetType(targetType)
                    .targetId(targetId)
                    .userId(userId)
                    .rating(rating)
                    .comment(comment)
                    .build());
        }

        return toDto(review, userId, resolveAuthorNames(List.of(userId)));
    }

    @Override
    @Transactional
    public void deleteReview(UUID userId, Long reviewId) {
        LearningReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đánh giá"));
        if (!userId.equals(review.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xoá đánh giá này");
        }

        LearningReviewTargetType targetType = review.getTargetType();
        Long targetId = review.getTargetId();
        reviewRepository.delete(review);

        if (targetType == LearningReviewTargetType.TYPING_LESSON) {
            typingLessonRepository.findById(targetId).ifPresent(this::recomputeTypingLessonStat);
        } else if (targetType == LearningReviewTargetType.WORDSET) {
            recomputeWordSetStat(targetId);
        }
    }

    private void recomputeTypingLessonStat(TypingLesson lesson) {
        long count = reviewRepository.countByTargetTypeAndTargetId(
                LearningReviewTargetType.TYPING_LESSON, lesson.getId());
        Double avg = count == 0
                ? 0.0
                : reviewRepository.findAvgRatingByTarget(LearningReviewTargetType.TYPING_LESSON, lesson.getId());
        double rounded = avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0;
        lesson.setRatingCount((int) count);
        lesson.setRatingAvg(rounded);
        typingLessonRepository.save(lesson);
    }

    private void recomputeWordSetStat(Long wordSetId) {
        wordSetStatRepo.findByWordSetId(wordSetId).ifPresent(stat -> {
            long count = reviewRepository.countByTargetTypeAndTargetId(
                    LearningReviewTargetType.WORDSET, wordSetId);
            Double avg = count == 0
                    ? 0.0
                    : reviewRepository.findAvgRatingByTarget(LearningReviewTargetType.WORDSET, wordSetId);
            double rounded = avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0;
            stat.setRatingCount(count);
            stat.setRatingAvg(rounded);
            wordSetStatRepo.save(stat);
        });
    }

    private void notifyWordSetOwner(WordSet wordset, UUID actorId) {
        try {
            if (wordset.getUser() == null || actorId.equals(wordset.getUser().getId())) {
                return;
            }
            User actor = userRepository.findById(actorId).orElse(null);
            if (actor == null) return;

            LegacyNotificationResDTO notification = LegacyNotificationResDTO.builder()
                    .type("rate")
                    .message("đã đánh giá bộ từ vựng <strong>" + wordset.getTitle() + "</strong> của bạn")
                    .targetType("wordset")
                    .targetId(Long.toString(wordset.getId()))
                    .timestamp(Instant.now())
                    .fromUser(userMapper.convertToUserResponseDTO(actor))
                    .build();

            messagingTemplate.convertAndSendToUser(
                    wordset.getUser().getId().toString(),
                    "/queue/notifications",
                    notification);
        } catch (Exception ignored) {
            // Do not fail review creation if WS notification fails
        }
    }

    private Map<UUID, String> resolveAuthorNames(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) return Map.of();
        Map<UUID, String> map = new HashMap<>();
        for (User u : userRepository.findAllById(ids)) {
            String display = safe(u.getFullName(), safe(u.getNickname(), safe(u.getUsername(), "Người dùng")));
            map.put(u.getId(), display);
        }
        return map;
    }

    private LearningReviewDTO toDto(
            LearningReview r,
            UUID currentUserId,
            Map<UUID, String> authorNames) {
        boolean isOwner = currentUserId != null && currentUserId.equals(r.getUserId());
        String authorName = isOwner ? "Bạn" : authorNames.getOrDefault(r.getUserId(), "Người dùng");
        return LearningReviewDTO.builder()
                .id(r.getId())
                .targetType(r.getTargetType())
                .targetId(r.getTargetId())
                .userId(r.getUserId())
                .authorName(authorName)
                .rating(r.getRating())
                .comment(r.getComment())
                .createdAt(r.getCreatedAt())
                .isOwner(isOwner)
                .build();
    }

    private String safe(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }
}
