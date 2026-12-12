package com.bunary.vocab.grammar.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.grammar.dto.GrammarAiExercisesRequest;
import com.bunary.vocab.grammar.dto.GrammarAiExercisesResponse;
import com.bunary.vocab.grammar.dto.GrammarAiTheoryRequest;
import com.bunary.vocab.grammar.dto.GrammarAiTheoryResponse;
import com.bunary.vocab.grammar.dto.GrammarCollectionDTO;
import com.bunary.vocab.grammar.service.GrammarAiService;
import com.bunary.vocab.grammar.service.GrammarService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class GrammarController {

    private final GrammarService grammarService;
    private final GrammarAiService grammarAiService;

    // --- Public / User endpoints ---

    @GetMapping("/grammar/collections")
    public ResponseEntity<SuccessReponseDTO<List<GrammarCollectionDTO>>> getPublishedCollections() {
        return ResponseEntity.ok(SuccessReponseDTO.<List<GrammarCollectionDTO>>builder()
                .statusCode(200)
                .message("Successfully")
                .data(grammarService.getPublishedCollections())
                .build());
    }

    @GetMapping("/grammar/collections/{stt}")
    public ResponseEntity<SuccessReponseDTO<GrammarCollectionDTO>> getPublishedCollectionDetail(
            @PathVariable String stt) {
        return ResponseEntity.ok(SuccessReponseDTO.<GrammarCollectionDTO>builder()
                .statusCode(200)
                .message("Successfully")
                .data(grammarService.getPublishedCollectionByStt(stt))
                .build());
    }

    // --- Admin CMS endpoints ---

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/grammar/collections")
    public ResponseEntity<SuccessReponseDTO<List<GrammarCollectionDTO>>> getAllCollectionsAdmin() {
        return ResponseEntity.ok(SuccessReponseDTO.<List<GrammarCollectionDTO>>builder()
                .statusCode(200)
                .message("Successfully")
                .data(grammarService.getAllCollectionsForAdmin())
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/grammar/collections")
    public ResponseEntity<SuccessReponseDTO<GrammarCollectionDTO>> createCollection(
            @RequestBody GrammarCollectionDTO dto) {
        GrammarCollectionDTO saved = grammarService.upsertCollection(dto.getStt(), dto);
        return ResponseEntity.status(201).body(SuccessReponseDTO.<GrammarCollectionDTO>builder()
                .statusCode(201)
                .message("Tạo chủ đề ngữ pháp thành công")
                .data(saved)
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/grammar/collections/{stt}")
    public ResponseEntity<SuccessReponseDTO<GrammarCollectionDTO>> updateCollection(
            @PathVariable String stt,
            @RequestBody GrammarCollectionDTO dto) {
        GrammarCollectionDTO saved = grammarService.upsertCollection(stt, dto);
        return ResponseEntity.ok(SuccessReponseDTO.<GrammarCollectionDTO>builder()
                .statusCode(200)
                .message("Cập nhật chủ đề ngữ pháp thành công")
                .data(saved)
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/admin/grammar/collections/{stt}/publish")
    public ResponseEntity<SuccessReponseDTO<GrammarCollectionDTO>> togglePublish(
            @PathVariable String stt) {
        return ResponseEntity.ok(SuccessReponseDTO.<GrammarCollectionDTO>builder()
                .statusCode(200)
                .message("Cập nhật trạng thái hiển thị thành công")
                .data(grammarService.togglePublish(stt))
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/admin/grammar/collections/{stt}")
    public ResponseEntity<SuccessReponseDTO<Void>> deleteCollection(@PathVariable String stt) {
        grammarService.deleteCollection(stt);
        return ResponseEntity.ok(SuccessReponseDTO.<Void>builder()
                .statusCode(200)
                .message("Đã xóa chủ đề ngữ pháp")
                .data(null)
                .build());
    }

    // --- Admin AI Generation endpoints ---

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/grammar/ai/generate-theory")
    public ResponseEntity<SuccessReponseDTO<GrammarAiTheoryResponse>> generateTheory(
            @RequestBody GrammarAiTheoryRequest request) {
        return ResponseEntity.ok(SuccessReponseDTO.<GrammarAiTheoryResponse>builder()
                .statusCode(200)
                .message("AI đã sinh lý thuyết ngữ pháp thành công")
                .data(grammarAiService.generateTheory(request))
                .build());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/grammar/ai/generate-exercises")
    public ResponseEntity<SuccessReponseDTO<GrammarAiExercisesResponse>> generateExercises(
            @RequestBody GrammarAiExercisesRequest request) {
        return ResponseEntity.ok(SuccessReponseDTO.<GrammarAiExercisesResponse>builder()
                .statusCode(200)
                .message("AI đã sinh bài tập ngữ pháp thành công")
                .data(grammarAiService.generateExercises(request))
                .build());
    }
}
