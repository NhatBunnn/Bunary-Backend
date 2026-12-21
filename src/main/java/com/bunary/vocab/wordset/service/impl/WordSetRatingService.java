package com.bunary.vocab.wordset.service.impl;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.review.dto.LearningReviewDTO;
import com.bunary.vocab.review.dto.LearningReviewRequest;
import com.bunary.vocab.review.model.LearningReview;
import com.bunary.vocab.review.model.LearningReviewTargetType;
import com.bunary.vocab.review.repository.LearningReviewRepository;
import com.bunary.vocab.review.service.LearningReviewService;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.mapper.UserMapper;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.wordset.dto.request.WordSetRatingReqDTO;
import com.bunary.vocab.wordset.dto.response.WordSetRatingResDTO;
import com.bunary.vocab.wordset.service.IWordSetRatingService;

import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service("wordSetRatingService")
public class WordSetRatingService implements IWordSetRatingService {

    private final LearningReviewRepository reviewRepo;
    private final LearningReviewService learningReviewService;
    private final SecurityUtil securityUtil;
    private final UserMapper userMapper;
    private final UserRepository userRepository;

    @Override
    public Page<WordSetRatingResDTO> findAllByWordSetId(long wordSetId, Pageable pageable) {
        Page<LearningReview> pages = reviewRepo.findAllByTargetTypeAndTargetId(
                LearningReviewTargetType.WORDSET, wordSetId, pageable);

        Set<UUID> userIds = new HashSet<>();
        pages.forEach(r -> userIds.add(r.getUserId()));
        Map<UUID, User> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            userRepository.findAllById(userIds).forEach(u -> userMap.put(u.getId(), u));
        }

        List<WordSetRatingResDTO> dtos = pages.stream().map(r -> {
            WordSetRatingResDTO dto = new WordSetRatingResDTO();
            dto.setId(r.getId());
            dto.setValue(r.getRating() != null ? r.getRating() : 0);
            dto.setComment(r.getComment());
            dto.setCreatedAt(r.getCreatedAt());
            dto.setUpdatedAt(r.getUpdatedAt());
            User u = userMap.get(r.getUserId());
            if (u != null) {
                dto.setUser(userMapper.convertToUserResponseDTO(u));
            }
            return dto;
        }).toList();

        return new PageImpl<>(dtos, pageable, pages.getTotalElements());
    }

    @Transactional
    @Override
    public WordSetRatingResDTO createOrUpdateRating(WordSetRatingReqDTO ratingReqDTO, long wordSetId) {
        if (ratingReqDTO.getValue() > 5 || ratingReqDTO.getValue() < 1) {
            throw new ApiException(ErrorCode.RATING_NOT_FOUND);
        }

        UUID userId = UUID.fromString(securityUtil.getCurrentUser().orElseThrow());
        LearningReviewDTO saved = learningReviewService.addOrUpdateReview(
                userId,
                new LearningReviewRequest(
                        LearningReviewTargetType.WORDSET,
                        wordSetId,
                        ratingReqDTO.getValue(),
                        ratingReqDTO.getComment()
                ));

        WordSetRatingResDTO dto = new WordSetRatingResDTO();
        dto.setId(saved.getId());
        dto.setValue(saved.getRating() != null ? saved.getRating() : 0);
        dto.setComment(saved.getComment());
        dto.setCreatedAt(saved.getCreatedAt());
        userRepository.findById(userId).ifPresent(u -> dto.setUser(userMapper.convertToUserResponseDTO(u)));
        return dto;
    }

    @Override
    public void delete(Long ratingId) {
        UUID userId = UUID.fromString(securityUtil.getCurrentUser().orElseThrow());
        learningReviewService.deleteReview(userId, ratingId);
    }

    public boolean isOwner(Long ratingId) {
        UUID currentUserId = UUID.fromString(securityUtil.getCurrentUser().orElseThrow());
        return reviewRepo.findById(ratingId)
                .map(r -> r.getUserId().equals(currentUserId))
                .orElse(false);
    }
}
