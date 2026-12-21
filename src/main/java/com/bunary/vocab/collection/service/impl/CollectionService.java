package com.bunary.vocab.collection.service.impl;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.collection.dto.request.CollectionItemReqDTO;
import com.bunary.vocab.collection.dto.request.CollectionReqDTO;
import com.bunary.vocab.collection.dto.response.CollectionItemResDTO;
import com.bunary.vocab.collection.dto.response.CollectionResDTO;
import com.bunary.vocab.collection.mapper.CollectionMapper;
import com.bunary.vocab.collection.model.Collection;
import com.bunary.vocab.collection.model.CollectionItem;
import com.bunary.vocab.collection.model.enums.CollectionItemAvailability;
import com.bunary.vocab.collection.model.enums.CollectionItemType;
import com.bunary.vocab.collection.repository.CollectionItemRepository;
import com.bunary.vocab.collection.repository.CollectionRepository;
import com.bunary.vocab.collection.resolver.CollectionItemResolvedData;
import com.bunary.vocab.collection.resolver.CollectionItemResolver;
import com.bunary.vocab.collection.service.ICollectionService;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.security.SecurityUtil;
import com.bunary.vocab.user.mapper.UserMapper;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.wordset.model.WordSet;
import com.bunary.vocab.wordset.repository.WordSetRepository;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Service
public class CollectionService implements ICollectionService {

    private final CollectionRepository collectionRepository;
    private final CollectionItemRepository collectionItemRepository;
    private final CollectionMapper collectionMapper;
    private final UserMapper userMapper;
    private final WordSetRepository wordSetRepository;
    private final SecurityUtil securityUtil;
    private final UserRepository userRepository;
    private final List<CollectionItemResolver> resolvers;

    private Map<CollectionItemType, CollectionItemResolver> resolverMap;

    @PostConstruct
    void initResolvers() {
        resolverMap = new EnumMap<>(CollectionItemType.class);
        for (CollectionItemResolver resolver : resolvers) {
            resolverMap.put(resolver.getType(), resolver);
        }
    }

    private CollectionItemResolver getResolver(CollectionItemType type) {
        CollectionItemResolver resolver = resolverMap.get(type);
        if (resolver == null) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }
        return resolver;
    }

    @Override
    public Collection save(Collection collection) {
        return this.collectionRepository.save(collection);
    }

    @Override
    public CollectionResDTO create(CollectionReqDTO collectionReqDTO) {
        User user = this.userRepository.findById(UUID.fromString(this.securityUtil.getCurrentUser().get()))
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));

        Collection collection = this.collectionMapper.convertToCollection(collectionReqDTO);
        collection.setUser(user);
        this.save(collection);

        CollectionResDTO collectionResDTO = this.collectionMapper.convertToCollectionResDTO(collection);
        collectionResDTO.setUser(this.userMapper.convertToUserResponseDTO(user));

        return collectionResDTO;
    }

    @Override
    public Page<CollectionResDTO> findAllWithUser(Pageable pageable) {
        Page<Collection> collections = this.collectionRepository.findAllWithUser(pageable);

        if (!collections.hasContent()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }

        List<CollectionResDTO> collectionDTOList = collections.map((c) -> {
            CollectionResDTO collectionResDTO = this.collectionMapper.convertToCollectionResDTO(c);
            if (c.getUser() != null) {
                collectionResDTO.setUser(this.userMapper.convertToUserResponseDTO(c.getUser()));
            }
            return collectionResDTO;
        }).toList();

        return new PageImpl<>(collectionDTOList, pageable, collections.getTotalElements());
    }

    @Override
    @Transactional
    public void addWordSetToCollection(Long collectionId, Long wordSetId) {
        CollectionItemReqDTO req = new CollectionItemReqDTO();
        req.setItemType(CollectionItemType.WORDSET);
        req.setItemId(wordSetId);
        addItem(collectionId, req);
    }

    @Override
    public CollectionResDTO findById(Long collectionId) {
        return this.collectionMapper.convertToCollectionResDTO(this.collectionRepository.findById(collectionId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND)));
    }

    @Override
    @Transactional
    public void removeCollectionAndWordSet(Long collectionId, Long wordSetId) {
        Collection collection = collectionRepository.findById(collectionId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));
        this.securityUtil.checkOwnerOrAdmin(collection.getUser() != null ? collection.getUser().getId() : null);

        boolean removed = false;
        if (collectionRepository.existsWordSetInCollection(collectionId, wordSetId)) {
            WordSet wordSet = this.wordSetRepository.findById(wordSetId)
                    .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));
            collection.getWordSets().remove(wordSet);
            this.save(collection);
            removed = true;
        }

        var itemOpt = collectionItemRepository.findByCollection_IdAndItemTypeAndItemId(
                collectionId, CollectionItemType.WORDSET, wordSetId);
        if (itemOpt.isPresent()) {
            collectionItemRepository.delete(itemOpt.get());
            removed = true;
        }

        if (!removed) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
    }

    @Override
    @Transactional
    public void removeCollection(Long collectionId) {
        Collection collection = collectionRepository.findById(collectionId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));
        this.securityUtil.checkOwnerOrAdmin(collection.getUser() != null ? collection.getUser().getId() : null);

        collection.getWordSets().clear();
        collection.getItems().clear();
        this.collectionRepository.delete(collection);
    }

    @Override
    public Page<CollectionResDTO> findAllByCurrentUser(Pageable pageable) {
        Page<Collection> collections = this.collectionRepository
                .findAllByUser_Id(UUID.fromString(this.securityUtil.getCurrentUser().get()), pageable);

        return this.collectionMapper.convertToCollectionResDTO(collections);
    }

    @Override
    @Transactional
    public CollectionItemResDTO addItem(Long collectionId, CollectionItemReqDTO request) {
        Collection collection = collectionRepository.findById(collectionId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));
        this.securityUtil.checkOwnerOrAdmin(collection.getUser() != null ? collection.getUser().getId() : null);

        CollectionItemType itemType = request.getItemType();
        Long itemId = request.getItemId();

        if (collectionItemRepository.existsByCollection_IdAndItemTypeAndItemId(collectionId, itemType, itemId)) {
            throw new ApiException(ErrorCode.ALREADY_EXISTS);
        }

        UUID currentUserId = this.securityUtil.getCurrentUser().map(UUID::fromString).orElse(null);
        boolean isAdmin = this.securityUtil.hasRole("ROLE_ADMIN");

        CollectionItemResolver resolver = getResolver(itemType);
        String snapshotTitle = resolver.resolveSnapshotTitleAndValidate(itemId, currentUserId, isAdmin);

        Integer maxSort = collectionItemRepository.findMaxSortOrderByCollectionId(collectionId);
        CollectionItem saved = collectionItemRepository.save(CollectionItem.builder()
                .collection(collection)
                .itemType(itemType)
                .itemId(itemId)
                .snapshotTitle(snapshotTitle)
                .sortOrder((maxSort != null ? maxSort : 0) + 1)
                .build());

        // Keep legacy join table in sync for WORDSET
        if (itemType == CollectionItemType.WORDSET && !collectionRepository.existsWordSetInCollection(collectionId, itemId)) {
            wordSetRepository.findById(itemId).ifPresent(ws -> {
                if (collection.getWordSets() == null) {
                    collection.setWordSets(new ArrayList<>());
                }
                collection.getWordSets().add(ws);
                collectionRepository.save(collection);
            });
        }

        Map<Long, CollectionItemResolvedData> resolvedMap = resolver.resolveBatch(List.of(itemId), currentUserId, isAdmin);
        return toItemResDTO(saved, resolvedMap.get(itemId));
    }

    @Override
    @Transactional
    public void removeItemById(Long collectionId, Long collectionItemId) {
        Collection collection = collectionRepository.findById(collectionId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));
        this.securityUtil.checkOwnerOrAdmin(collection.getUser() != null ? collection.getUser().getId() : null);

        CollectionItem item = collectionItemRepository.findByIdAndCollection_Id(collectionItemId, collectionId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (item.getItemType() == CollectionItemType.WORDSET && collection.getWordSets() != null) {
            collection.getWordSets().removeIf(ws -> ws.getId().equals(item.getItemId()));
            collectionRepository.save(collection);
        }

        collectionItemRepository.delete(item);
    }

    @Override
    @Transactional
    public void removeItem(Long collectionId, CollectionItemType itemType, Long itemId) {
        Collection collection = collectionRepository.findById(collectionId)
                .orElseThrow(() -> new ApiException(ErrorCode.ID_NOT_FOUND));
        this.securityUtil.checkOwnerOrAdmin(collection.getUser() != null ? collection.getUser().getId() : null);

        CollectionItem item = collectionItemRepository
                .findByCollection_IdAndItemTypeAndItemId(collectionId, itemType, itemId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (itemType == CollectionItemType.WORDSET && collection.getWordSets() != null) {
            collection.getWordSets().removeIf(ws -> ws.getId().equals(itemId));
            collectionRepository.save(collection);
        }

        collectionItemRepository.delete(item);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CollectionItemResDTO> getItems(Long collectionId, List<CollectionItemType> types, Pageable pageable) {
        if (!collectionRepository.existsById(collectionId)) {
            throw new ApiException(ErrorCode.ID_NOT_FOUND);
        }

        Page<CollectionItem> page = (types != null && !types.isEmpty())
                ? collectionItemRepository.findAllByCollection_IdAndItemTypeInOrderBySortOrderAscIdAsc(
                        collectionId, types, pageable)
                : collectionItemRepository.findAllByCollection_IdOrderBySortOrderAscIdAsc(collectionId, pageable);

        if (!page.hasContent()) {
            return new PageImpl<>(List.of(), pageable, page.getTotalElements());
        }

        UUID viewerUserId = this.securityUtil.getCurrentUser().map(UUID::fromString).orElse(null);
        boolean isAdmin = this.securityUtil.hasRole("ROLE_ADMIN");

        Map<CollectionItemType, List<Long>> idsByType = page.getContent().stream()
                .collect(Collectors.groupingBy(
                        CollectionItem::getItemType,
                        Collectors.mapping(CollectionItem::getItemId, Collectors.toList())));

        Map<CollectionItemType, Map<Long, CollectionItemResolvedData>> resolvedByType = new EnumMap<>(CollectionItemType.class);
        for (Map.Entry<CollectionItemType, List<Long>> entry : idsByType.entrySet()) {
            CollectionItemResolver resolver = resolverMap.get(entry.getKey());
            if (resolver != null) {
                resolvedByType.put(entry.getKey(), resolver.resolveBatch(entry.getValue(), viewerUserId, isAdmin));
            }
        }

        List<CollectionItemResDTO> dtos = page.getContent().stream()
                .map(ci -> {
                    Map<Long, CollectionItemResolvedData> map = resolvedByType.get(ci.getItemType());
                    CollectionItemResolvedData resolved = map != null ? map.get(ci.getItemId()) : null;
                    return toItemResDTO(ci, resolved);
                })
                .toList();

        return new PageImpl<>(dtos, pageable, page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> getMyMembershipCollectionIds(CollectionItemType itemType, Long itemId) {
        UUID currentUserId = this.securityUtil.getCurrentUser()
                .map(UUID::fromString)
                .orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN));

        return collectionItemRepository.findCollectionIdsByUserIdAndItem(currentUserId, itemType, itemId);
    }

    private CollectionItemResDTO toItemResDTO(CollectionItem ci, CollectionItemResolvedData resolved) {
        if (resolved == null) {
            return CollectionItemResDTO.builder()
                    .id(ci.getId())
                    .itemType(ci.getItemType())
                    .itemId(ci.getItemId())
                    .sortOrder(ci.getSortOrder())
                    .addedAt(ci.getCreatedAt())
                    .availability(CollectionItemAvailability.DELETED)
                    .title(ci.getSnapshotTitle())
                    .build();
        }

        if (resolved.getAvailability() == CollectionItemAvailability.PRIVATE) {
            return CollectionItemResDTO.builder()
                    .id(ci.getId())
                    .itemType(ci.getItemType())
                    .itemId(ci.getItemId())
                    .sortOrder(ci.getSortOrder())
                    .addedAt(ci.getCreatedAt())
                    .availability(CollectionItemAvailability.PRIVATE)
                    .title(ci.getSnapshotTitle())
                    .build();
        }

        return CollectionItemResDTO.builder()
                .id(ci.getId())
                .itemType(ci.getItemType())
                .itemId(ci.getItemId())
                .sortOrder(ci.getSortOrder())
                .addedAt(ci.getCreatedAt())
                .availability(CollectionItemAvailability.AVAILABLE)
                .title(resolved.getTitle() != null ? resolved.getTitle() : ci.getSnapshotTitle())
                .subtitle(resolved.getSubtitle())
                .thumbnailUrl(resolved.getThumbnailUrl())
                .slug(resolved.getSlug())
                .route(resolved.getRoute())
                .meta(resolved.getMeta())
                .build();
    }
}
