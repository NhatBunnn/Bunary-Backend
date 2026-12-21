package com.bunary.vocab.wordset.service.impl;


import com.bunary.vocab.wordset.service.IWordSetService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.bunary.vocab.ai.model.AiTicketType;
import com.bunary.vocab.ai.service.IAiQueueService;
import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.user.dto.response.UserResponseDTO;
import com.bunary.vocab.wordset.dto.response.WordSetReponseDTO;
import com.bunary.vocab.wordset.dto.response.WordSetStatResDTO;
import com.bunary.vocab.wordset.dto.request.TagReqDTO;
import com.bunary.vocab.word.dto.request.WordRequestDTO;
import com.bunary.vocab.wordset.dto.request.WordSetRequestDTO;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.collection.mapper.CollectionMapper;
import com.bunary.vocab.wordset.mapper.TagMapper;
import com.bunary.vocab.user.mapper.UserMapper;
import com.bunary.vocab.word.mapper.WordMapper;
import com.bunary.vocab.wordset.mapper.WordSetMapper;
import com.bunary.vocab.wordset.mapper.WordSetStatMapper;
import com.bunary.vocab.wordset.model.Tag;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.word.model.Word;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.WordSetStat;
import com.bunary.vocab.wordset.model.enums.ModerationStatusEnum;
import com.bunary.vocab.wordset.model.enums.VisibilityEnum;
import com.bunary.vocab.wordset.model.WordSetTag;
import com.bunary.vocab.wordset.repository.TagRepository;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.word.repository.WordRepository;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.wordset.repository.WordSetStatRepo;
import com.bunary.vocab.wordset.repository.WordSetTagRepository;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.media.service.impl.CloudinaryService;
import com.bunary.vocab.wordset.specification.WordSetSpec;
import com.bunary.vocab.user.dto.event.ActorEventDTO;
import com.bunary.vocab.wordset.util.WordSetStatCalculator;
import com.bunary.vocab.wordset.dto.event.WordSetEventDTO;
import com.bunary.vocab.wordset.dto.event.WordSetModerationQueuePayload;
import com.bunary.vocab.wordset.event.WordsetCreatedEvent;
import com.bunary.vocab.wordset.service.WordSetModerationTier1Service;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@AllArgsConstructor
@Service
public class WordSetService implements IWordSetService {
    private static final String MODERATION_COOLDOWN_PREFIX = "ws:mod:cooldown:";
    private static final Duration MODERATION_COOLDOWN_TTL = Duration.ofSeconds(30);

    private final WordSetRepository wordSetRepository;
    private final WordSetMapper wordSetMapper;
    private final WordMapper wordMapper;
    private final UserMapper userMapper;
    private final CollectionMapper collectionMapper;
    private final CloudinaryService cloudinaryService;
    private final SecurityUtil securityUtil;
    private final WordRepository wordRepository;
    private final WordSetStatRepo wordSetStatRepo;
    private final WordSetStatMapper wordSetStatMapper;
    private final TagMapper tagMapper;
    private final UserRepository userRepository;
    private final TagRepository tagRepository;
    private final WordSetTagRepository wordSetTagRepository;
    private final WordSetModerationTier1Service moderationTier1Service;
    private final IAiQueueService aiQueueService;
    private final StringRedisTemplate redisTemplate;

    // Event Publisher
    private final ApplicationEventPublisher publisher;

    @Override
    public WordSet save(WordSet wordSet) {
        return this.wordSetRepository.save(wordSet);
    }

    @Override
    public Page<WordSet> findAllEntities(Pageable pageable) {
        return this.wordSetRepository.findAll(pageable);
    }

    @Override
    public Page<WordSetReponseDTO> findAllWithAuthor(Pageable pageable) {
        Page<WordSet> page = this.wordSetRepository.findAllWithAuthor(pageable);

        List<WordSetReponseDTO> dtoList = page.stream().map(ws -> {
            WordSetReponseDTO dto = wordSetMapper.convertToWordSetReponseDTO(ws);

            if (ws.getUser() != null) {
                dto.setAuthor(this.userMapper.convertToUserResponseDTO(ws.getUser()));
            }

            return dto;
        }).toList();

        return new PageImpl<>(dtoList, pageable, page.getTotalElements());
    }

    @Override
    @Transactional
    public WordSetReponseDTO update(WordSetRequestDTO wordSetDTO, Long wordSetId, MultipartFile file) throws Exception {

        WordSet wordSet = this.wordSetRepository.findByIdWithWords(wordSetId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        // check access permission
        this.checkAccess(wordSet);

        wordSet.setTitle(wordSetDTO.getTitle());
        wordSet.setDescription(wordSetDTO.getDescription());
        if (wordSetDTO.getVisibility() == null) {
            wordSet.setVisibility(VisibilityEnum.PRIVATE);
        }
        wordSet.setVisibility(wordSetDTO.getVisibility());
        wordSet.setLevel(wordSetDTO.getLevel());

        try {
            if (file != null) {
                String src = this.cloudinaryService.uploadFile(file);
                wordSet.setThumbnail(src);
            } else if (wordSetDTO.getThumbnail() != null && !wordSetDTO.getThumbnail().isEmpty()) {
                wordSet.setThumbnail(wordSetDTO.getThumbnail());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Tags
        // Lấy tất cả tags từ DB
        List<Tag> dbTags = this.tagRepository.findAll();

        // Tạo danh sách tags từ DTO
        List<Tag> tags = new ArrayList<>();
        if (wordSetDTO.getTags() != null) {
            for (TagReqDTO t : wordSetDTO.getTags()) {
                Tag dbTag = dbTags.stream()
                        .filter(tag -> tag.getName().equalsIgnoreCase(t.getName()))
                        .findFirst()
                        .orElseThrow(() -> new RuntimeException("Tag not found: " + t.getName()));

                tags.add(dbTag);
            }
        }
        // gán tags cho wordset
        List<WordSetTag> wordSetTags = new ArrayList<>();
        for (Tag tag : tags) {
            WordSetTag wordSetTag = new WordSetTag();
            wordSetTag.setWordSet(wordSet);
            wordSetTag.setTag(tag);
            wordSetTags.add(wordSetTag);
        }
        wordSet.setWordSetTags(wordSetTags);

        this.wordSetTagRepository.saveAll(wordSetTags);

        if (wordSetDTO.getRemovedWordIds() != null && !wordSetDTO.getRemovedWordIds().isEmpty()) {
            List<Word> words = this.wordRepository.findAllById(wordSetDTO.getRemovedWordIds());
            wordSet.getWords().removeAll(words);
        }

        if (wordSetDTO.getWord() != null && !wordSetDTO.getWord().isEmpty()) {
            List<Long> wordsId = wordSetDTO.getWord()
                    .stream()
                    .filter(w -> w.getId() != null)
                    .map(w -> w.getId())
                    .toList();

            if (!wordsId.isEmpty()) {
                long count = wordSetRepository.countWordsInWordSet(wordSetId, wordsId);

                if (count != wordsId.size()) {
                    throw new ApiException(ErrorCode.NOT_FOUND);
                }
            }

            // Cách phổ biến đển so sánh ID entiy và ID dto
            Map<Long, Word> existingWords = wordSet.getWords().stream()
                    .collect(Collectors.toMap(Word::getId, w -> w));

            List<Word> newWords = new ArrayList<>();
            for (WordRequestDTO w : wordSetDTO.getWord()) {
                if (w.getId() != null) {
                    Word word = existingWords.get(w.getId());
                    if (word != null) {
                        word.setIpa(w.getIpa());
                        word.setMeaning(w.getMeaning());
                        word.setPartOfSpeech(w.getPartOfSpeech());
                        word.setTerm(w.getTerm());
                        word.setThumbnail(w.getThumbnail());
                    }
                } else {
                    Word word = this.wordMapper.convertToWord(w);
                    word.setWordSet(wordSet);
                    newWords.add(word);
                }
            }

            wordSet.getWords().addAll(newWords);
        }

        WordSet currentWordSet = this.save(wordSet);

        // update words count tin
        WordSetStat stat = this.wordSetStatRepo.findByWordSetId(wordSetId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));
        stat.setWordCount(wordSetDTO.getWord() != null ? (long) wordSetDTO.getWord().size() : 0L);
        this.wordSetStatRepo.save(stat);

        // end
        List<WordSetModerationTier1Service.WordCheckItem> tier1Items = toCheckItemsFromEntities(
                currentWordSet.getWords());
        this.moderationTier1Service.validate(currentWordSet.getTitle(), currentWordSet.getDescription(), tier1Items);

        long nextVersion = (currentWordSet.getModerationVersion() != null ? currentWordSet.getModerationVersion() : 0L)
                + 1L;
        currentWordSet.setModerationVersion(nextVersion);
        currentWordSet.setModerationStatus(ModerationStatusEnum.PENDING);
        currentWordSet.setModerationReason(null);
        currentWordSet = this.save(currentWordSet);

        UUID ownerId = currentWordSet.getUser() != null ? currentWordSet.getUser().getId()
                : UUID.fromString(this.securityUtil.getCurrentUser().get());
        scheduleTier2ModerationAfterCommit(currentWordSet.getId(), ownerId, nextVersion);

        WordSetReponseDTO result = this.wordSetMapper.convertToWordSetReponseDTO(currentWordSet);
        result.setTags(this.tagMapper.convertToResDTO(tags));

        return result;

    }

    @Override
    @Transactional
    public WordSetReponseDTO createWordSet(WordSetRequestDTO wordSetDTO, MultipartFile file) throws Exception {
        // Tier 1 moderation (0 token AI)
        this.moderationTier1Service.validate(
                wordSetDTO.getTitle(),
                wordSetDTO.getDescription(),
                toCheckItemsFromDto(wordSetDTO.getWord()));

        // Wordset
        WordSet wordSet = this.wordSetMapper.convertToWordSet(wordSetDTO);
        if (wordSetDTO.getVisibility() == null) {
            wordSet.setVisibility(VisibilityEnum.PRIVATE);
        }
        wordSet.setModerationStatus(ModerationStatusEnum.PENDING);
        wordSet.setModerationReason(null);
        wordSet.setModerationVersion(1L);
        User user = this.userRepository.findById(UUID.fromString(this.securityUtil.getCurrentUser().get()))
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        wordSet.setUser(user);

        try {
            if (file != null) {
                String src = this.cloudinaryService.uploadFile(file);
                wordSet.setThumbnail(src);
            } else if (wordSetDTO.getThumbnail() != null && !wordSetDTO.getThumbnail().isEmpty()) {
                wordSet.setThumbnail(wordSetDTO.getThumbnail());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Tags
        // Lấy tất cả tags từ DB
        List<Tag> dbTags = this.tagRepository.findAll();

        // Tạo danh sách tags từ DTO
        List<Tag> tags = new ArrayList<>();
        if (wordSetDTO.getTags() != null) {
            for (TagReqDTO t : wordSetDTO.getTags()) {
                // tìm tag trong DB theo name (bỏ qua chữ hoa thường)
                Tag dbTag = dbTags.stream()
                        .filter(tag -> tag.getName().equalsIgnoreCase(t.getName()))
                        .findFirst()
                        .orElseThrow(() -> new RuntimeException("Tag not found: " + t.getName()));

                tags.add(dbTag);
            }
        }
        // gán tags cho wordset
        List<WordSetTag> wordSetTags = new ArrayList<>();
        for (Tag tag : tags) {
            WordSetTag wordSetTag = new WordSetTag();
            wordSetTag.setWordSet(wordSet);
            wordSetTag.setTag(tag);
            wordSetTags.add(wordSetTag);
        }
        wordSet.setWordSetTags(wordSetTags);

        this.wordSetTagRepository.saveAll(wordSetTags);

        // Words
        List<Word> words = new ArrayList<>();
        if (wordSetDTO.getWord() != null) {
            words = wordSetDTO.getWord().stream().map((w) -> {
                Word word = this.wordMapper.convertToWord(w);
                word.setWordSet(wordSet);
                return word;
            }).toList();
        }

        wordSet.setWords(words);

        WordSet curWordSet = this.save(wordSet);

        // update words count tin
        WordSetStat stat = new WordSetStat();
        stat.setViewCount((long) 0);
        stat.setStudyCount(0);
        stat.setRatingAvg(0);
        stat.setPopularityScore(0);
        stat.setWordCount(wordSetDTO.getWord() != null ? (long) wordSetDTO.getWord().size() : 0L);
        stat.setWordSet(curWordSet);

        this.wordSetStatRepo.save(stat);

        // end
        scheduleTier2ModerationAfterCommit(curWordSet.getId(), user.getId(), curWordSet.getModerationVersion());

        WordSetReponseDTO result = this.wordSetMapper.convertToWordSetReponseDTO(curWordSet);
        result.setTags(this.tagMapper.convertToResDTO(tags));

        // event publish
        ActorEventDTO actor = ActorEventDTO.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .avatar(user.getAvatar())
                .build();

        WordSetEventDTO wordSetEvent = WordSetEventDTO.builder()
                .id(curWordSet.getId())
                .title(curWordSet.getTitle())
                .visibility(curWordSet.getVisibility())
                .build();

        publisher.publishEvent(new WordsetCreatedEvent(this,
                wordSetEvent,
                actor));

        return result;
    }

    @Override
    public Page<WordSetReponseDTO> findAllByCollectionId(Long collectionId,
            Pageable pageable) {
        return this.wordSetMapper
                .convertToWordSetReponseDTO(this.wordSetRepository.findByCollections_Id(collectionId, pageable));
    }

    @Override
    public WordSetReponseDTO findById(Long id) {

        WordSet wordSet = this.wordSetRepository.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        checkViewPermission(wordSet);

        WordSetReponseDTO wordSetDTO = this.wordSetMapper.convertToWordSetReponseDTO(wordSet);
        wordSetDTO.setAuthor(this.userMapper.convertToUserResponseDTO(wordSet.getUser()));
        wordSetDTO.setStat(this.wordSetStatMapper.convertToResDTO(wordSet.getWordSetStat()));
        wordSetDTO.getCollections().addAll(this.collectionMapper.convertToCollectionResDTO(wordSet.getCollections()));

        return wordSetDTO;
    }

    @Override
    public WordSetReponseDTO findByIdWithWords(Long id) {
        WordSet wordSet = this.wordSetRepository.findByIdWithWordsAndUser(id)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        checkViewPermission(wordSet);

        WordSetReponseDTO wordSetDTO = this.wordSetMapper.convertToWordSetReponseDTO(wordSet);
        wordSetDTO.getWords().addAll(this.wordMapper.convertToWordReponseDTO(wordSet.getWords()));

        return wordSetDTO;
    }

    @Override
    public Page<WordSetReponseDTO> findAllByVisibilityWithUser(String visibility, Pageable pageable) {
        VisibilityEnum visibilityEnum = VisibilityEnum.valueOf(visibility);

        Page<WordSet> page = this.wordSetRepository.findAllByVisibilityWithUser(visibilityEnum, pageable);

        List<WordSetReponseDTO> dtoList = page.stream().map(ws -> {
            WordSetReponseDTO dto = wordSetMapper.convertToWordSetReponseDTO(ws);

            dto.setAuthor(this.userMapper.convertToUserResponseDTO(ws.getUser()));

            return dto;
        }).toList();

        return new PageImpl<>(dtoList, pageable, page.getTotalElements());
    }

    @Override
    public Page<WordSetReponseDTO> findAllByCurrentUser(Pageable pageable) {
        Page<WordSet> page = this.wordSetRepository
                .findAllByUserId(UUID.fromString(this.securityUtil.getCurrentUser().get()), pageable);

        List<WordSetReponseDTO> list = page.stream().map(ws -> {
            WordSetReponseDTO wordSetReponseDTO = this.wordSetMapper.convertToWordSetReponseDTO(ws);
            return wordSetReponseDTO;
        }).toList();
        return new PageImpl<>(list, pageable, page.getTotalElements());
    }

    @Override
    public void removeWordSet(Long wordsetId) {
        WordSet wordSet = this.wordSetRepository.findById(wordsetId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        this.checkAccess(wordSet);

        if (wordSet.getCollections() != null)
            wordSet.getCollections().clear();
        if (wordSet.getWords() != null)
            wordSet.getWords().clear();

        this.wordSetRepository.delete(wordSet);
    }

    @Transactional
    public void recalculateAllPopularityScores() {
        List<WordSetStat> allStats = wordSetStatRepo.findAll();

        for (WordSetStat stat : allStats) {
            double popularity = WordSetStatCalculator.calculatePopularityScore(stat);
            stat.setPopularityScore(popularity);
        }

        wordSetStatRepo.saveAll(allStats);
    }

    public WordSetStat createDefaultStat(WordSet wordSet) {
        WordSetStat stat = new WordSetStat();
        stat.setViewCount((long) 0);
        stat.setStudyCount(0);
        stat.setRatingAvg(0);
        stat.setPopularityScore(0);
        stat.setWordSet(wordSet);
        return this.wordSetStatRepo.save(stat);
    }

    @Transactional
    @Override
    public Page<WordSetReponseDTO> findAll(Map<String, String> params, Pageable pageable) {
        Specification<WordSet> spec = Specification.where(null);

        // filter keyword
        String keyword = params.get("keyword");
        if (keyword != null && !keyword.isBlank()) {
            spec = spec.and(WordSetSpec.hasKeyword(keyword));
        }

        // filter visibility
        String visibilityStr = params.get("visibility");
        if (visibilityStr != null && !visibilityStr.isBlank()) {
            try {
                VisibilityEnum visibilityEnum = VisibilityEnum.valueOf(visibilityStr.toUpperCase());
                spec = spec.and(WordSetSpec.hasVisibility(visibilityEnum));
            } catch (IllegalArgumentException ignored) {
            }
        }

        // filter isSystem (system pre-built vs user-created)
        String isSystemStr = params.get("isSystem");
        if (isSystemStr != null && !isSystemStr.isBlank()) {
            if ("true".equalsIgnoreCase(isSystemStr)) {
                spec = spec.and(WordSetSpec.hasIsSystem(true));
            } else if ("false".equalsIgnoreCase(isSystemStr)) {
                spec = spec.and(WordSetSpec.hasIsSystem(false));
            }
        }

        // filter standaloneOnly (wordsets not inside a topic)
        if ("true".equalsIgnoreCase(params.get("standaloneOnly"))) {
            spec = spec.and(WordSetSpec.hasTopicIsNull());
        }

        // Only expose approved wordsets on public listings
        spec = spec.and(WordSetSpec.isModerationApproved());

        // fetch join user and stat (avoid N+1)
        spec = spec.and(WordSetSpec.fetchUserAndStat());

        // dynamic sort
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        String sortParam = params.get("sort");
        if (sortParam != null && !sortParam.isBlank()) {
            String[] parts = sortParam.split(",");
            String field = parts[0].trim();
            Sort.Direction dir = (parts.length > 1 && parts[1].trim().equalsIgnoreCase("asc"))
                    ? Sort.Direction.ASC : Sort.Direction.DESC;

            switch (field.toLowerCase()) {
                case "popularityscore" -> sort = Sort.by(dir, "wordSetStat.popularityScore");
                case "createdat" -> sort = Sort.by(dir, "createdAt");
                case "studycount" -> sort = Sort.by(dir, "wordSetStat.studyCount");
                case "viewcount" -> sort = Sort.by(dir, "wordSetStat.viewCount");
            }
        }

        Pageable pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        Page<WordSet> wordSetPage = this.wordSetRepository.findAll(spec, pageRequest);

        List<WordSetReponseDTO> list = wordSetPage.getContent().stream().map(ws -> {
            WordSetReponseDTO dto = this.wordSetMapper.convertToWordSetReponseDTO(ws);
            if (ws.getUser() != null) {
                dto.setAuthor(this.userMapper.convertToUserResponseDTO(ws.getUser()));
            }
            if (ws.getWordSetStat() != null) {
                dto.setStat(this.wordSetStatMapper.convertToResDTO(ws.getWordSetStat()));
            }
            return dto;
        }).toList();

        return new PageImpl<>(list, pageable, wordSetPage.getTotalElements());
    }

    @Override
    public Page<WordSetReponseDTO> searchWordSets(String keyword, Pageable pageable) {
        Page<WordSet> wordsetsPage = this.wordSetRepository.searchWithVisibility(keyword, VisibilityEnum.PUBLIC,
                pageable);

        List<WordSetReponseDTO> wordsets = wordsetsPage.stream()
                .map(ws -> this.wordSetMapper.convertToWordSetReponseDTO(ws))
                .collect(Collectors.toList());

        return new PageImpl<>(
                wordsets,
                pageable,
                wordsetsPage.getTotalElements());
    }

    public void checkAccess(WordSet wordSet) {
        UUID ownerId = wordSet.getUser() != null ? wordSet.getUser().getId() : null;
        this.securityUtil.checkOwnerOrAdmin(ownerId);
    }

    @Override
    @Transactional
    public WordSetReponseDTO resubmitModeration(Long wordSetId) {
        WordSet wordSet = this.wordSetRepository.findByIdWithWordsAndUser(wordSetId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        this.checkAccess(wordSet);

        ModerationStatusEnum currentStatus = wordSet.getModerationStatus();
        if (currentStatus != ModerationStatusEnum.FAILED && currentStatus != ModerationStatusEnum.REJECTED) {
            throw new ApiException(ErrorCode.WORDSET_MODERATION_NOT_ALLOWED);
        }

        String cooldownKey = MODERATION_COOLDOWN_PREFIX + wordSetId;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey))) {
            throw new ApiException(ErrorCode.WORDSET_RESUBMIT_COOLDOWN);
        }

        this.moderationTier1Service.validate(
                wordSet.getTitle(),
                wordSet.getDescription(),
                toCheckItemsFromEntities(wordSet.getWords()));

        long nextVersion = (wordSet.getModerationVersion() != null ? wordSet.getModerationVersion() : 0L) + 1L;
        wordSet.setModerationVersion(nextVersion);
        wordSet.setModerationStatus(ModerationStatusEnum.PENDING);
        wordSet.setModerationReason(null);
        WordSet saved = this.save(wordSet);

        redisTemplate.opsForValue().set(cooldownKey, "1", MODERATION_COOLDOWN_TTL);

        UUID ownerId = saved.getUser() != null ? saved.getUser().getId()
                : UUID.fromString(this.securityUtil.getCurrentUser().get());
        scheduleTier2ModerationAfterCommit(saved.getId(), ownerId, nextVersion);

        return this.wordSetMapper.convertToWordSetReponseDTO(saved);
    }

    private void checkViewPermission(WordSet wordSet) {
        boolean isPrivate = VisibilityEnum.PRIVATE.equals(wordSet.getVisibility());
        boolean isUnapproved = wordSet.getModerationStatus() != null
                && wordSet.getModerationStatus() != ModerationStatusEnum.APPROVED;

        if (!isPrivate && !isUnapproved) {
            return;
        }

        String currentUserStr = securityUtil.getCurrentUser().orElse(null);
        if (currentUserStr == null) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        UUID userId = UUID.fromString(currentUserStr);
        boolean isOwner = wordSet.getUser() != null && wordSet.getUser().getId().equals(userId);
        boolean isAdmin = securityUtil.getCurrentUserRoles().contains("ROLE_ADMIN");
        if (!isOwner && !isAdmin) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
    }

    private void scheduleTier2ModerationAfterCommit(Long wordSetId, UUID userId, Long version) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    enqueueTier2Moderation(wordSetId, userId, version);
                }
            });
        } else {
            enqueueTier2Moderation(wordSetId, userId, version);
        }
    }

    private void enqueueTier2Moderation(Long wordSetId, UUID userId, Long version) {
        try {
            aiQueueService.enqueue(
                    userId,
                    AiTicketType.WORDSET_MODERATION,
                    WordSetModerationQueuePayload.builder()
                            .wordSetId(wordSetId)
                            .moderationVersion(version)
                            .build());
        } catch (Exception e) {
            log.warn("Could not enqueue Tier 2 moderation for WordSet {}: {}", wordSetId, e.getMessage());
            wordSetRepository.findById(wordSetId).ifPresent(ws -> {
                if (Objects.equals(ws.getModerationVersion(), version)) {
                    ws.setModerationStatus(ModerationStatusEnum.FAILED);
                    ws.setModerationReason("Hàng đợi AI đang bận, vui lòng bấm Gửi duyệt lại sau ít phút.");
                    wordSetRepository.save(ws);
                }
            });
        }
    }

    private List<WordSetModerationTier1Service.WordCheckItem> toCheckItemsFromDto(List<WordRequestDTO> dtoWords) {
        if (dtoWords == null) {
            return List.of();
        }
        return dtoWords.stream()
                .map(w -> new WordSetModerationTier1Service.WordCheckItem(w.getTerm(), w.getMeaning(), null))
                .toList();
    }

    private List<WordSetModerationTier1Service.WordCheckItem> toCheckItemsFromEntities(List<Word> entities) {
        if (entities == null) {
            return List.of();
        }
        return entities.stream()
                .map(w -> new WordSetModerationTier1Service.WordCheckItem(w.getTerm(), w.getMeaning(), w.getExample()))
                .toList();
    }

}
