package com.bunary.vocab.wordset.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.common.dto.response.PageResponseDTO;
import com.bunary.vocab.wordset.dto.response.WordSetRatingResDTO;
import com.bunary.vocab.wordset.dto.request.WordSetRatingReqDTO;
import com.bunary.vocab.wordset.service.IWordSetRatingService;
import com.bunary.vocab.util.PageableUtil;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1/wordsets")
public class WordSetRatingController {
        private final IWordSetRatingService ratingService;

        @PostMapping("{wordSetId}/ratings")
        public ResponseEntity<?> createOrUpdateRating(@Valid @RequestBody WordSetRatingReqDTO ratingReqDTO,
                        @PathVariable long wordSetId) {

                WordSetRatingResDTO result = this.ratingService.createOrUpdateRating(ratingReqDTO, wordSetId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Rating created successfully")
                                                .data(result)
                                                .build());
        }

        @PreAuthorize("hasRole('ADMIN') or @wordSetRatingService.isOwner(#ratingId)")
        @DeleteMapping("/ratings/{ratingId}")
        public ResponseEntity<?> delete(@PathVariable Long ratingId) {

                this.ratingService.delete(ratingId);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Rating created successfully")
                                                .build());
        }

        @GetMapping("{wordSetId}/ratings")
        public ResponseEntity<?> findAllByWordSetId(@PathVariable long wordSetId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size,
                        @RequestParam(defaultValue = "id,asc") String[] sort) {

                Pageable pageable = PageableUtil.createPageable(page, size, sort);

                Page<WordSetRatingResDTO> result = this.ratingService.findAllByWordSetId(wordSetId, pageable);

                return ResponseEntity.ok()
                                .body(SuccessReponseDTO.builder()
                                                .statusCode(200)
                                                .message("Successfully")
                                                .data(result.getContent())
                                                .pagination(new PageResponseDTO(result))
                                                .build());
        }
}
