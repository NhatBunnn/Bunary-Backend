package com.bunary.vocab.resource.word.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.resource.word.dto.response.WordMorphemeDetailResDTO;
import com.bunary.vocab.resource.word.dto.response.WordMorphemeRelationResDTO;
import com.bunary.vocab.resource.word.dto.response.WordResourceResDTO;
import com.bunary.vocab.resource.word.service.IWordResourceService;

import lombok.AllArgsConstructor;

@AllArgsConstructor
@RestController
@RequestMapping("/api/v1")
public class WordResourceController {
    private final IWordResourceService wordResourceService;

    @GetMapping("/wordresources/search")
    public ResponseEntity<?> search(@RequestParam String keyword) {

        List<WordResourceResDTO> result = this.wordResourceService.search(keyword);

        return ResponseEntity.ok()
                .body(SuccessReponseDTO.builder()
                        .statusCode(201)
                        .message("Successfully")
                        .data(result)
                        .build());
    }

    @GetMapping("/wordresources/get")
    public ResponseEntity<?> getByWord(@RequestParam String word) {
        WordResourceResDTO result = this.wordResourceService.getByWord(word);

        return ResponseEntity.ok()
                .body(SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(result)
                        .build());
    }

    @GetMapping("/wordresources/morphemes")
    public ResponseEntity<?> listMorphemes(@RequestParam(required = false, defaultValue = "ALL") String type) {
        List<WordMorphemeRelationResDTO> result = this.wordResourceService.listMorphemes(type);

        return ResponseEntity.ok()
                .body(SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(result)
                        .build());
    }

    @GetMapping("/wordresources/morphemes/{token}")
    public ResponseEntity<?> getMorphemeDetail(@PathVariable String token) {
        WordMorphemeDetailResDTO result = this.wordResourceService.getMorphemeDetail(token);

        return ResponseEntity.ok()
                .body(SuccessReponseDTO.builder()
                        .statusCode(200)
                        .message("Successfully")
                        .data(result)
                        .build());
    }

}
