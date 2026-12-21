package com.bunary.vocab.wordset.service.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.bunary.vocab.user.mapper.UserMapper;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.word.dto.response.WordReponseDTO;
import com.bunary.vocab.word.model.Word;
import com.bunary.vocab.wordset.dto.request.WordSetTopicRequest;
import com.bunary.vocab.wordset.dto.response.WordSetReponseDTO;
import com.bunary.vocab.wordset.dto.response.WordSetTopicDTO;
import com.bunary.vocab.wordset.mapper.WordSetMapper;
import com.bunary.vocab.wordset.mapper.WordSetStatMapper;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.model.WordSetStat;
import com.bunary.vocab.wordset.model.WordSetTopic;
import com.bunary.vocab.wordset.model.enums.ModerationStatusEnum;
import com.bunary.vocab.wordset.model.enums.VisibilityEnum;
import com.bunary.vocab.wordset.model.enums.WordSetLevelEnum;
import com.bunary.vocab.wordset.repository.WordSetRepository;
import com.bunary.vocab.wordset.repository.WordSetStatRepo;
import com.bunary.vocab.wordset.repository.WordSetTopicRepository;
import com.bunary.vocab.wordset.service.WordSetTopicService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WordSetTopicServiceImpl implements WordSetTopicService {

    private static final int MAX_USER_TOPICS = 50;

    private final WordSetTopicRepository topicRepository;
    private final WordSetRepository wordSetRepository;
    private final WordSetStatRepo wordSetStatRepo;
    private final UserRepository userRepository;
    private final WordSetMapper wordSetMapper;
    private final WordSetStatMapper wordSetStatMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public Map<String, List<WordSetTopicDTO>> getTopicsOverview(UUID currentUserId) {
        List<WordSetTopic> sysList = topicRepository.findAllByOwnerIdIsNullOrderBySortOrderAscIdAsc();
        List<WordSetTopic> pubList = topicRepository.findAllByOwnerIdIsNotNullAndVisibilityOrderByIdDesc("PUBLIC");
        List<WordSetTopic> myList = currentUserId == null
                ? List.of()
                : topicRepository.findAllByOwnerIdOrderByIdDesc(currentUserId);

        Set<UUID> authorIds = new HashSet<>();
        pubList.forEach(t -> { if (t.getOwnerId() != null) authorIds.add(t.getOwnerId()); });
        myList.forEach(t -> { if (t.getOwnerId() != null) authorIds.add(t.getOwnerId()); });
        Map<UUID, String> authorNames = resolveAuthorNames(authorIds);

        Map<String, List<WordSetTopicDTO>> res = new HashMap<>();
        res.put("systemTopics", sysList.stream().map(t -> toDto(t, false, currentUserId, authorNames)).toList());
        res.put("publicTopics", pubList.stream().map(t -> toDto(t, false, currentUserId, authorNames)).toList());
        res.put("myTopics", myList.stream().map(t -> toDto(t, false, currentUserId, authorNames)).toList());
        return res;
    }

    @Override
    @Transactional(readOnly = true)
    public WordSetTopicDTO getTopicDetail(Long topicId, UUID currentUserId) {
        WordSetTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy Topic"));

        boolean isOwner = currentUserId != null && topic.getOwnerId() != null && topic.getOwnerId().equals(currentUserId);
        if ("PRIVATE".equalsIgnoreCase(topic.getVisibility()) && !isOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xem Topic riêng tư này");
        }

        Map<UUID, String> authorNames = resolveAuthorNames(
                topic.getOwnerId() != null ? List.of(topic.getOwnerId()) : List.of()
        );
        return toDto(topic, true, currentUserId, authorNames);
    }

    @Override
    @Transactional
    public WordSetTopicDTO createTopic(UUID userId, WordSetTopicRequest request) {
        if (topicRepository.countByOwnerId(userId) >= MAX_USER_TOPICS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Bạn đã đạt giới hạn tối đa " + MAX_USER_TOPICS + " Topic.");
        }
        String title = request.getTitle() != null ? request.getTitle().trim() : "";
        if (title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên Topic không được để trống");
        }

        String vis = "PUBLIC".equalsIgnoreCase(request.getVisibility()) ? "PUBLIC" : "PRIVATE";
        WordSetTopic saved = topicRepository.save(WordSetTopic.builder()
                .title(title)
                .description(request.getDescription() != null ? request.getDescription().trim() : "")
                .ownerId(userId)
                .visibility(vis)
                .sortOrder(0)
                .build());

        return toDto(saved, false, userId, resolveAuthorNames(List.of(userId)));
    }

    @Override
    @Transactional
    public void attachWordSet(UUID userId, Long topicId, Long wordSetId) {
        WordSetTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy Topic"));
        if (!userId.equals(topic.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền thêm vào Topic này");
        }

        WordSet wordSet = wordSetRepository.findById(wordSetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy WordSet"));
        if (wordSet.getUser() == null || !userId.equals(wordSet.getUser().getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không phải chủ sở hữu WordSet này");
        }

        wordSet.setTopic(topic);
        wordSetRepository.save(wordSet);
    }

    @Override
    @Transactional
    public void deleteTopic(UUID userId, Long topicId) {
        WordSetTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy Topic"));
        if (!userId.equals(topic.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền xoá Topic này");
        }

        if (topic.getWordSets() != null) {
            for (WordSet ws : topic.getWordSets()) {
                ws.setTopic(null);
            }
            wordSetRepository.saveAll(topic.getWordSets());
        }
        topicRepository.delete(topic);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WordSetTopicDTO> getSystemTopicsForAdmin() {
        return topicRepository.findAllByOwnerIdIsNullOrderBySortOrderAscIdAsc()
                .stream()
                .map(t -> toDto(t, true, null, Map.of(), true))
                .toList();
    }

    @Override
    @Transactional
    public WordSetTopicDTO upsertSystemTopic(Long topicId, WordSetTopicDTO dto, UUID adminUserId) {
        String title = dto.getTitle() != null ? dto.getTitle().trim() : "";
        if (title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên Topic không được để trống");
        }

        WordSetTopic topic = topicId != null
                ? topicRepository.findById(topicId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy Topic"))
                : WordSetTopic.builder().build();

        topic.setTitle(title);
        topic.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : "");
        topic.setOwnerId(null);
        topic.setVisibility("SYSTEM");
        topic.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);

        WordSetTopic savedTopic = topicRepository.save(topic);

        User adminUser = adminUserId != null ? userRepository.findById(adminUserId).orElse(null) : null;

        // Detach old sets not in incoming list
        Set<Long> keepIds = new HashSet<>();
        if (dto.getWordSets() != null) {
            for (WordSetReponseDTO wsDto : dto.getWordSets()) {
                if (wsDto.getId() != null) keepIds.add(wsDto.getId());
            }
        }
        if (savedTopic.getWordSets() != null) {
            for (WordSet existing : savedTopic.getWordSets()) {
                if (!keepIds.contains(existing.getId())) {
                    existing.setTopic(null);
                    wordSetRepository.save(existing);
                }
            }
        }

        List<WordSet> finalSets = new ArrayList<>();
        if (dto.getWordSets() != null) {
            for (WordSetReponseDTO wsDto : dto.getWordSets()) {
                if (wsDto.getTitle() == null || wsDto.getTitle().isBlank()) continue;
                WordSet ws = wsDto.getId() != null
                        ? wordSetRepository.findById(wsDto.getId()).orElseGet(WordSet::new)
                        : new WordSet();

                boolean isNew = ws.getId() == null;
                ws.setTitle(wsDto.getTitle().trim());
                ws.setDescription(wsDto.getDescription() != null ? wsDto.getDescription().trim() : "");
                ws.setThumbnail(wsDto.getThumbnail() != null ? wsDto.getThumbnail().trim() : null);
                ws.setLevel(wsDto.getLevel() != null ? wsDto.getLevel() : WordSetLevelEnum.A1);
                ws.setVisibility(VisibilityEnum.PUBLIC);
                ws.setModerationStatus(ModerationStatusEnum.APPROVED);
                ws.setIsSystem(true);
                ws.setTopic(savedTopic);
                if (ws.getUser() == null && adminUser != null) {
                    ws.setUser(adminUser);
                }

                if (ws.getWords() == null) {
                    ws.setWords(new ArrayList<>());
                } else {
                    ws.getWords().clear();
                }

                if (wsDto.getWords() != null) {
                    for (WordReponseDTO wDto : wsDto.getWords()) {
                        if (wDto.getTerm() == null || wDto.getTerm().isBlank()) continue;
                        Word w = new Word();
                        w.setTerm(wDto.getTerm().trim());
                        w.setMeaning(wDto.getMeaning() != null ? wDto.getMeaning().trim() : "");
                        w.setIpa(wDto.getIpa() != null ? wDto.getIpa().trim() : "");
                        w.setPartOfSpeech(wDto.getPartOfSpeech() != null ? wDto.getPartOfSpeech().trim() : "");
                        w.setExample(wDto.getExample() != null ? wDto.getExample().trim() : "");
                        w.setExampleMeaning(wDto.getExampleMeaning() != null ? wDto.getExampleMeaning().trim() : "");
                        w.setThumbnail(wDto.getThumbnail() != null ? wDto.getThumbnail().trim() : null);
                        w.setWordSet(ws);
                        ws.getWords().add(w);
                    }
                }

                WordSet savedWs = wordSetRepository.save(ws);
                if (isNew && wordSetStatRepo.findByWordSetId(savedWs.getId()).isEmpty()) {
                    WordSetStat stat = new WordSetStat();
                    stat.setWordSet(savedWs);
                    stat.setViewCount(0L);
                    stat.setStudyCount(0);
                    stat.setRatingAvg(0);
                    stat.setRatingCount(0L);
                    stat.setPopularityScore(0);
                    wordSetStatRepo.save(stat);
                }
                finalSets.add(savedWs);
            }
        }
        savedTopic.setWordSets(finalSets);

        return toDto(savedTopic, true, null, Map.of(), true);
    }

    @Override
    @Transactional
    public void deleteSystemTopic(Long topicId) {
        WordSetTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy Topic"));
        if (topic.getWordSets() != null) {
            for (WordSet ws : topic.getWordSets()) {
                ws.setTopic(null);
            }
            wordSetRepository.saveAll(topic.getWordSets());
        }
        topicRepository.delete(topic);
    }

    @Override
    @Transactional
    public boolean toggleWordSetSystemFlag(Long wordSetId) {
        WordSet ws = wordSetRepository.findById(wordSetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy WordSet"));
        boolean next = !Boolean.TRUE.equals(ws.getIsSystem());
        ws.setIsSystem(next);
        wordSetRepository.save(ws);
        return next;
    }

    private WordSetTopicDTO toDto(
            WordSetTopic topic,
            boolean includeWordSets,
            UUID currentUserId,
            Map<UUID, String> authorNames) {
        return toDto(topic, includeWordSets, currentUserId, authorNames, false);
    }

    private WordSetTopicDTO toDto(
            WordSetTopic topic,
            boolean includeWordSets,
            UUID currentUserId,
            Map<UUID, String> authorNames,
            boolean includeWords) {
        boolean isOwner = currentUserId != null && topic.getOwnerId() != null && topic.getOwnerId().equals(currentUserId);
        String authorName = topic.getOwnerId() == null
                ? "Bunary"
                : (isOwner ? "Bạn" : authorNames.getOrDefault(topic.getOwnerId(), "Người dùng"));

        List<WordSet> sets = topic.getWordSets() != null ? topic.getWordSets() : List.of();
        List<WordSet> visibleSets = sets.stream()
                .filter(ws -> ws.getDeletedAt() == null)
                .filter(ws -> isOwner || ws.getVisibility() == VisibilityEnum.PUBLIC)
                .toList();

        long totalRatingCount = 0;
        double weightedSum = 0.0;
        for (WordSet ws : visibleSets) {
            if (ws.getWordSetStat() != null && ws.getWordSetStat().getRatingCount() > 0) {
                long rc = ws.getWordSetStat().getRatingCount();
                double ra = ws.getWordSetStat().getRatingAvg();
                totalRatingCount += rc;
                weightedSum += ra * rc;
            }
        }
        double ratingAvg = totalRatingCount > 0 ? Math.round((weightedSum / totalRatingCount) * 10.0) / 10.0 : 0.0;

        List<WordSetReponseDTO> setDtos = null;
        if (includeWordSets) {
            setDtos = visibleSets.stream().map(ws -> {
                WordSetReponseDTO dto = wordSetMapper.convertToWordSetReponseDTO(ws);
                if (ws.getUser() != null) {
                    dto.setAuthor(userMapper.convertToUserResponseDTO(ws.getUser()));
                }
                if (ws.getWordSetStat() != null) {
                    dto.setStat(wordSetStatMapper.convertToResDTO(ws.getWordSetStat()));
                }
                if (includeWords && ws.getWords() != null) {
                    dto.setWords(ws.getWords().stream().map(w -> {
                        WordReponseDTO wDto = new WordReponseDTO();
                        wDto.setId(w.getId());
                        wDto.setTerm(w.getTerm());
                        wDto.setMeaning(w.getMeaning());
                        wDto.setIpa(w.getIpa());
                        wDto.setPartOfSpeech(w.getPartOfSpeech());
                        wDto.setExample(w.getExample());
                        wDto.setExampleMeaning(w.getExampleMeaning());
                        wDto.setThumbnail(w.getThumbnail());
                        return wDto;
                    }).toList());
                }
                return dto;
            }).toList();
        }

        return WordSetTopicDTO.builder()
                .id(topic.getId())
                .title(topic.getTitle())
                .description(topic.getDescription())
                .ownerId(topic.getOwnerId())
                .authorName(authorName)
                .visibility(topic.getVisibility() != null ? topic.getVisibility() : "PRIVATE")
                .sortOrder(topic.getSortOrder())
                .isOwner(isOwner)
                .wordSetCount(visibleSets.size())
                .ratingAvg(ratingAvg)
                .ratingCount(totalRatingCount)
                .wordSets(setDtos)
                .build();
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

    private String safe(String val, String fallback) {
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }
}
