package com.bunary.vocab.learning.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.learning.dto.response.UserWsRecentResDTO;
import com.bunary.vocab.learning.service.IUserWsRecentSvc;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.model.UserWordSetProgress;
import com.bunary.vocab.user.model.enums.StudyModeEnum;
import com.bunary.vocab.user.repository.UserWsProgressRepo;
import com.bunary.vocab.wordset.dto.response.WordSetReponseDTO;
import com.bunary.vocab.wordset.mapper.WordSetMapper;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.repository.WordSetRepository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class UserWsRecentSvc implements IUserWsRecentSvc {
    // Repository
    private final WordSetRepository wordSetRepository;
    private final UserWsProgressRepo userWsProgressRepo;

    // Mapper
    private final WordSetMapper wordSetMapper;

    // Security
    private final SecurityUtil securityUtil;

    @Transactional
    @Override
    public void record(Long wordsetId) {
        if (!this.wordSetRepository.existsById(wordsetId)) {
            throw new ApiException(ErrorCode.ID_NOT_FOUND);
        }

        UUID currentUserId = UUID.fromString(securityUtil.getCurrentUser().get());
        Instant now = Instant.now();

        UserWordSetProgress progress = this.userWsProgressRepo
                .findTopByUserIdAndWordSetIdOrderByLastStudiedAtDesc(currentUserId, wordsetId)
                .orElseGet(() -> {
                    UserWordSetProgress created = new UserWordSetProgress();
                    created.setUser(User.builder().id(currentUserId).build());
                    created.setWordSet(WordSet.builder().id(wordsetId).build());
                    created.setStudyMode(StudyModeEnum.FLASHCARD);
                    return created;
                });

        progress.setLearnCount(progress.getLearnCount() + 1);
        progress.setLastStudiedAt(now);

        this.userWsProgressRepo.save(progress);
    }

    @Transactional
    @Override
    public Page<UserWsRecentResDTO> findAllByCurrentUser(Map<String, String> params, Pageable pageable) {
        UUID currUserId = securityUtil.getCurrentUserId();

        Specification<UserWordSetProgress> spec = (root, query, cb) -> cb.equal(root.get("user").get("id"), currUserId);

        String keyword = params.get("keyword");
        if (keyword != null && !keyword.isBlank()) {
            spec = spec.and((root, query, cb) -> {
                Join<UserWordSetProgress, WordSet> wordSetJoin = root.join("wordSet", JoinType.LEFT);
                return cb.like(cb.lower(wordSetJoin.get("title")), "%" + keyword.toLowerCase().trim() + "%");
            });
        }

        spec = spec.and((root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("wordSet", JoinType.LEFT);
            }
            return cb.conjunction();
        });

        Sort sort = Sort.by(Sort.Direction.DESC, "lastStudiedAt");
        String sortParam = params.get("sort");
        if (sortParam != null && !sortParam.isBlank()) {
            String[] parts = sortParam.split(",");
            String field = parts[0].trim();
            Sort.Direction dir = (parts.length > 1 && parts[1].trim().equalsIgnoreCase("asc"))
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;

            if ("lastlearnedat".equalsIgnoreCase(field) || "laststudiedat".equalsIgnoreCase(field)) {
                sort = Sort.by(dir, "lastStudiedAt");
            }
        }

        Pageable pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        Page<UserWordSetProgress> pageResult = this.userWsProgressRepo.findAll(spec, pageRequest);

        List<UserWsRecentResDTO> dtos = pageResult.getContent().stream().map(progress -> {
            WordSetReponseDTO wSetReponseDTO = this.wordSetMapper.convertToWordSetReponseDTO(progress.getWordSet());
            return UserWsRecentResDTO.builder()
                    .lastLearnedAt(progress.getLastStudiedAt())
                    .wordSet(wSetReponseDTO)
                    .build();
        }).toList();

        return new PageImpl<>(dtos, pageable, pageResult.getTotalElements());
    }

}
