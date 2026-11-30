package com.bunary.vocab.quest.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.quest.dto.response.QuestsOverviewResDTO;
import com.bunary.vocab.quest.model.enums.QuestCode;
import com.bunary.vocab.quest.service.IQuestService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/quests")
@RequiredArgsConstructor
public class QuestController {

    private final IQuestService questService;

    @GetMapping
    public ResponseEntity<?> getQuests() {
        QuestsOverviewResDTO result = questService.getQuestsOverview();
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Lấy danh sách nhiệm vụ thành công")
                .data(result)
                .build());
    }

    @PostMapping("/{code}/claim")
    public ResponseEntity<?> claimQuest(@PathVariable QuestCode code) {
        QuestsOverviewResDTO result = questService.claimQuest(code);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Nhận thưởng nhiệm vụ thành công")
                .data(result)
                .build());
    }
}
