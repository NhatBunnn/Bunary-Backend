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
import com.bunary.vocab.wordset.dto.response.WordSetReponseDTO;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.learning.dto.response.UserWsRecentResDTO;
import com.bunary.vocab.learning.mapper.UserWsRecentMapper;
import com.bunary.vocab.learning.model.UserWordSetRecent;
import com.bunary.vocab.learning.repository.UserWsRecentRepo;
import com.bunary.vocab.learning.service.IUserWsRecentSvc;
import com.bunary.vocab.wordset.mapper.WordSetMapper;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.security.SecurityUtil;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class UserWsRecentSvc implements IUserWsRecentSvc {
    // Repository
    private final WordSetRepository wordSetRepository;
    private final UserWsRecentRepo userWsRecentRepo;

    // Mapper
    private final UserWsRecentMapper userWsRecentMapper;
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

        UserWordSetRecent userWordSetRecent = this.userWsRecentRepo.findByWordSetIdAndUserId(wordsetId,
                currentUserId).orElse(null);

        if (userWordSetRecent == null) {
            userWordSetRecent = new UserWordSetRecent();
            userWordSetRecent.setLastLearnedAt(Instant.now());

            User user = User.builder().id(currentUserId).build();
            userWordSetRecent.setUser(user);

            WordSet wordSet = WordSet.builder().id(wordsetId).build();
            userWordSetRecent.setWordSet(wordSet);
        } else {
            userWordSetRecent.setLastLearnedAt(Instant.now());
        }

        this.userWsRecentRepo.save(userWordSetRecent);
    }

    @Transactional
    @Override
    public Page<UserWsRecentResDTO> findAllByCurrentUser(Map<String, String> params, Pageable pageable) {
        UUID currUserId = securityUtil.getCurrentUserId();

        Specification<UserWordSetRecent> spec = (root, query, cb) -> cb.equal(root.get("user").get("id"), currUserId);

        String keyword = params.get("keyword");
        if (keyword != null && !keyword.isBlank()) {
            spec = spec.and((root, query, cb) -> {
                Join<UserWordSetRecent, WordSet> wordSetJoin = root.join("wordSet", JoinType.LEFT);
                return cb.like(cb.lower(wordSetJoin.get("title")), "%" + keyword.toLowerCase().trim() + "%");
            });
        }

        spec = spec.and((root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("wordSet", JoinType.LEFT);
            }
            return cb.conjunction();
        });

        Sort sort = Sort.by(Sort.Direction.DESC, "lastLearnedAt");
        String sortParam = params.get("sort");
        if (sortParam != null && !sortParam.isBlank()) {
            String[] parts = sortParam.split(",");
            String field = parts[0].trim();
            Sort.Direction dir = (parts.length > 1 && parts[1].trim().equalsIgnoreCase("asc"))
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;

            if ("lastlearnedat".equalsIgnoreCase(field)) {
                sort = Sort.by(dir, "lastLearnedAt");
            }
        }

        Pageable pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        Page<UserWordSetRecent> pageResult = this.userWsRecentRepo.findAll(spec, pageRequest);

        List<UserWsRecentResDTO> dtos = pageResult.getContent().stream().map((uwsr) -> {
            UserWsRecentResDTO dto = this.userWsRecentMapper.toResponseDto(uwsr);
            WordSetReponseDTO wSetReponseDTO = this.wordSetMapper.convertToWordSetReponseDTO(uwsr.getWordSet());
            dto.setWordSet(wSetReponseDTO);
            return dto;
        }).toList();

        return new PageImpl<>(dtos, pageable, pageResult.getTotalElements());
    }

}
