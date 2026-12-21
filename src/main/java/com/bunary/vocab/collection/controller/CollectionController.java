package com.bunary.vocab.collection.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.collection.dto.request.CollectionItemReqDTO;
import com.bunary.vocab.collection.dto.request.CollectionReqDTO;
import com.bunary.vocab.collection.dto.response.CollectionItemResDTO;
import com.bunary.vocab.collection.dto.response.CollectionResDTO;
import com.bunary.vocab.collection.model.enums.CollectionItemType;
import com.bunary.vocab.collection.service.ICollectionService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.common.dto.response.PageResponseDTO;
import com.bunary.vocab.util.PageableUtil;
import com.bunary.vocab.wordset.dto.response.WordSetReponseDTO;
import com.bunary.vocab.wordset.service.IWordSetService;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1")
public class CollectionController {
        private final ICollectionService collectionService;
        private final IWordSetService wordSetService;

        @PostMapping("/collections")
        public ResponseEntity<?> create(@Valid @RequestBody CollectionReqDTO collection) throws Exception {

                CollectionResDTO result = this.collectionService.create(collection);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Collection created successfully")
                                                .data(result)
                                                .build());
        }

        @GetMapping("/collections")
        public ResponseEntity<?> findAllWithUser(
                        @RequestParam(required = false) String include,

                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size,
                        @RequestParam(defaultValue = "id,asc") String[] sort) {

                Pageable pageable = PageableUtil.createPageable(page, size, sort);

                boolean includeUser = include != null && include.contains("user");

                Page<CollectionResDTO> result = null;
                if (includeUser) {
                        result = this.collectionService.findAllWithUser(pageable);
                }

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Fetched all collections successfully")
                                                .data(result.getContent())
                                                .pagination(new PageResponseDTO(result))
                                                .build());
        }

        @GetMapping("/collections/me")
        public ResponseEntity<?> findAllByMe(@RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size,
                        @RequestParam(defaultValue = "id,asc") String[] sort) {

                Pageable pageable = PageableUtil.createPageable(page, size, sort);

                Page<CollectionResDTO> result = this.collectionService.findAllByCurrentUser(pageable);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Fetched all collections successfully")
                                                .data(result.getContent())
                                                .pagination(new PageResponseDTO(result))
                                                .build());
        }

        @PostMapping("/collections/{collectionId}/wordsets/{wordSetId}")
        public ResponseEntity<?> addWordSetToCollection(@PathVariable Long collectionId,
                        @PathVariable Long wordSetId) throws Exception {

                this.collectionService.addWordSetToCollection(collectionId, wordSetId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("WordSet added to collection successfully")
                                                .build());
        }

        @PostMapping("/collections/{collectionId}/wordsets")
        public ResponseEntity<?> getWordsetsByCollectionId(@PathVariable Long collectionId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size,
                        @RequestParam(defaultValue = "id,asc") String[] sort) {

                Pageable pageable = PageableUtil.createPageable(page, size, sort);

                Page<WordSetReponseDTO> result = this.wordSetService.findAllByCollectionId(collectionId, pageable);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(201)
                                                .message("Colections retrieved successfully")
                                                .data(result.getContent())
                                                .pagination(new PageResponseDTO(result))
                                                .build());
        }

        @PostMapping("/collections/{collectionId}")
        public ResponseEntity<?> findById(@PathVariable Long collectionId) {

                CollectionResDTO result = this.collectionService.findById(collectionId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(201)
                                                .message("Colections retrieved successfully")
                                                .data(result)
                                                .build());
        }

        @DeleteMapping("/collections/{collectionId}/wordsets/{wordSetId}")
        public ResponseEntity<?> removeCollectionAndWordSet(@PathVariable Long collectionId,
                        @PathVariable Long wordSetId) {

                this.collectionService.removeCollectionAndWordSet(collectionId, wordSetId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(201)
                                                .message("Colections deleted successfully")
                                                .build());
        }

        @DeleteMapping("/collections/{collectionId}")
        public ResponseEntity<?> removeCollection(@PathVariable Long collectionId) {
                this.collectionService.removeCollection(collectionId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(201)
                                                .message("Colections deleted successfully")
                                                .build());
        }

        // ---- Generic Collection Items (Multi-type) ----

        @PostMapping("/collections/{collectionId}/items")
        public ResponseEntity<?> addItemToCollection(
                        @PathVariable Long collectionId,
                        @Valid @RequestBody CollectionItemReqDTO request) {

                CollectionItemResDTO result = this.collectionService.addItem(collectionId, request);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Item added to collection successfully")
                                                .data(result)
                                                .build());
        }

        @GetMapping("/collections/{collectionId}/items")
        public ResponseEntity<?> getItemsByCollectionId(
                        @PathVariable Long collectionId,
                        @RequestParam(required = false) List<CollectionItemType> type,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "50") int size,
                        @RequestParam(defaultValue = "sortOrder,asc") String[] sort) {

                Pageable pageable = PageableUtil.createPageable(page, size, sort);
                Page<CollectionItemResDTO> result = this.collectionService.getItems(collectionId, type, pageable);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Collection items retrieved successfully")
                                                .data(result.getContent())
                                                .pagination(new PageResponseDTO(result))
                                                .build());
        }

        @DeleteMapping("/collections/{collectionId}/items/{collectionItemId}")
        public ResponseEntity<?> removeItemById(
                        @PathVariable Long collectionId,
                        @PathVariable Long collectionItemId) {

                this.collectionService.removeItemById(collectionId, collectionItemId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Item removed from collection successfully")
                                                .build());
        }

        @DeleteMapping("/collections/{collectionId}/items")
        public ResponseEntity<?> removeItemByTypeAndId(
                        @PathVariable Long collectionId,
                        @RequestParam CollectionItemType itemType,
                        @RequestParam Long itemId) {

                this.collectionService.removeItem(collectionId, itemType, itemId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Item removed from collection successfully")
                                                .build());
        }

        @GetMapping("/collections/me/membership")
        public ResponseEntity<?> getMyMembership(
                        @RequestParam CollectionItemType itemType,
                        @RequestParam Long itemId) {

                List<Long> collectionIds = this.collectionService.getMyMembershipCollectionIds(itemType, itemId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Fetched collection membership successfully")
                                                .data(collectionIds)
                                                .build());
        }
}
