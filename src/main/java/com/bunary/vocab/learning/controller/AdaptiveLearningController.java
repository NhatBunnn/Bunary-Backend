package com.bunary.vocab.learning.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bunary.vocab.ai.dto.request.AiStoryQueuePayload;
import com.bunary.vocab.ai.dto.response.AiQueueTicketResponse;
import com.bunary.vocab.ai.model.AiTicketType;
import com.bunary.vocab.ai.service.IAiQueueService;
import com.bunary.vocab.common.dto.SuccessReponseDTO;
import com.bunary.vocab.learning.dto.request.GenerateStoryReqDTO;
import com.bunary.vocab.learning.dto.request.RoadmapUpdateReqDTO;
import com.bunary.vocab.learning.dto.request.Sm2ReviewReqDTO;
import com.bunary.vocab.learning.dto.request.StartLearningSessionReqDTO;
import com.bunary.vocab.learning.dto.request.SubmitStage3ReqDTO;
import com.bunary.vocab.learning.dto.response.AiStoryResDTO;
import com.bunary.vocab.learning.dto.response.LeaderboardItemResDTO;
import com.bunary.vocab.learning.dto.response.MemoryDiagnosticResDTO;
import com.bunary.vocab.learning.dto.response.StartLearningSessionResDTO;
import com.bunary.vocab.learning.dto.response.SubmitStage3ResDTO;
import com.bunary.vocab.learning.dto.response.UserWordSetRoadmapProgressResDTO;
import com.bunary.vocab.learning.dto.response.UserWordProgressResDTO;
import com.bunary.vocab.learning.service.IAdaptiveLearningSvc;
import com.bunary.vocab.security.SecurityUtil;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/learning")
@RequiredArgsConstructor
public class AdaptiveLearningController {

        private final IAdaptiveLearningSvc adaptiveLearningSvc;
        private final IAiQueueService aiQueueService;
        private final SecurityUtil securityUtil;

        /**
         * Lấy dữ liệu phân tích chẩn đoán trí nhớ 3 màu (X-quang) của bộ từ vựng
         */
        @GetMapping("/wordsets/{wordSetId}/diagnostics")
        public ResponseEntity<SuccessReponseDTO> getMemoryDiagnostics(@PathVariable Long wordSetId) {
                MemoryDiagnosticResDTO diagnostic = adaptiveLearningSvc.getMemoryDiagnostics(wordSetId);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Lấy chẩn đoán trí nhớ thành công")
                                .data(diagnostic)
                                .build());
        }

        /**
         * Nộp kết quả ôn tập từ vựng & tính toán thuật toán SuperMemo-2 (SM-2)
         */
        @PostMapping("/wordsets/{wordSetId}/review-word")
        public ResponseEntity<SuccessReponseDTO> submitWordReview(
                        @PathVariable Long wordSetId,
                        @Valid @RequestBody Sm2ReviewReqDTO req) {
                UserWordProgressResDTO result = adaptiveLearningSvc.submitWordReview(wordSetId, req);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Cập nhật tiến trình SM-2 thành công")
                                .data(result)
                                .build());
        }

        /**
         * Lấy danh sách từ vựng đến hạn cần ôn tập hôm nay chống quên
         */
        @GetMapping("/wordsets/{wordSetId}/due-words")
        public ResponseEntity<SuccessReponseDTO> getWordsDueForReview(@PathVariable Long wordSetId) {
                List<UserWordProgressResDTO> dueWords = adaptiveLearningSvc.getWordsDueForReview(wordSetId);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Lấy danh sách từ cần ôn tập thành công")
                                .data(dueWords)
                                .build());
        }

        /**
         * Lấy trạng thái tiến trình Lộ trình 3 Chặng của người học
         */
        @GetMapping("/wordsets/{wordSetId}/roadmap")
        public ResponseEntity<SuccessReponseDTO> getRoadmapProgress(@PathVariable Long wordSetId) {
                UserWordSetRoadmapProgressResDTO roadmap = adaptiveLearningSvc.getRoadmapProgress(wordSetId);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Lấy tiến trình lộ trình thành công")
                                .data(roadmap)
                                .build());
        }

    /**
     * Khởi tạo phiên học 1 lần (chống replay/tua nhanh; tự random đề cho Trạm 3)
     */
    @PostMapping("/sessions/start")
    public ResponseEntity<SuccessReponseDTO> startLearningSession(
            @Valid @RequestBody StartLearningSessionReqDTO req) {
        StartLearningSessionResDTO res = adaptiveLearningSvc.startLearningSession(req);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Khởi tạo phiên học thành công")
                .data(res)
                .build());
    }

    /**
     * Nộp bài Trạm 3 để Backend tự chấm điểm, tự tính thời gian & cập nhật lộ trình
     */
    @PostMapping("/wordsets/{wordSetId}/stage3/submit")
    public ResponseEntity<SuccessReponseDTO> submitStage3Test(
            @PathVariable Long wordSetId,
            @Valid @RequestBody SubmitStage3ReqDTO req) {
        SubmitStage3ResDTO res = adaptiveLearningSvc.submitStage3Test(wordSetId, req);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Chấm điểm bài thi thành công")
                .data(res)
                .build());
    }

    /**
     * Cập nhật vượt trạm / kết quả làm bài trắc nghiệm, thi thử thách
     */
    @PutMapping("/wordsets/{wordSetId}/roadmap")
    public ResponseEntity<SuccessReponseDTO> updateRoadmapProgress(
            @PathVariable Long wordSetId,
            @RequestBody RoadmapUpdateReqDTO req) {
        UserWordSetRoadmapProgressResDTO updated = adaptiveLearningSvc.updateRoadmapProgress(wordSetId, req);
        return ResponseEntity.ok(SuccessReponseDTO.builder()
                .statusCode(200)
                .message("Cập nhật lộ trình học thành công")
                .data(updated)
                .build());
    }

        /**
         * Lấy Bảng Vàng Cao Thủ (Top 5 Leaderboard) của bộ từ vựng
         */
        @GetMapping("/wordsets/{wordSetId}/leaderboard")
        public ResponseEntity<SuccessReponseDTO> getLeaderboard(@PathVariable Long wordSetId) {
                List<LeaderboardItemResDTO> leaderboard = adaptiveLearningSvc.getLeaderboard(wordSetId);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Lấy bảng xếp hạng thành công")
                                .data(leaderboard)
                                .build());
        }

        /**
         * Lấy truyện AI Storyteller đã cache của bộ từ vựng
         */
        @GetMapping("/wordsets/{wordSetId}/story")
        public ResponseEntity<SuccessReponseDTO> getAiStory(@PathVariable Long wordSetId) {
                AiStoryResDTO story = adaptiveLearningSvc.getStory(wordSetId);
                return ResponseEntity.ok(SuccessReponseDTO.builder()
                                .statusCode(200)
                                .message("Lấy truyện AI thành công")
                                .data(story)
                                .build());
        }

        /**
         * Sinh mới truyện tranh 9 cảnh + ảnh lưới 3x3 bằng Cloudflare Workers AI (Kimi
         * K2.7 + FLUX.2)
         */
        @PostMapping("/wordsets/{wordSetId}/story/generate")
        public ResponseEntity<SuccessReponseDTO> generateAiStory(
                        @PathVariable Long wordSetId,
                        @RequestBody(required = false) GenerateStoryReqDTO req) {
                AiQueueTicketResponse ticket = aiQueueService.enqueue(
                                securityUtil.getCurrentUserId(),
                                AiTicketType.AI_STORY,
                                AiStoryQueuePayload.builder().wordSetId(wordSetId).req(req).build());
                return ResponseEntity.accepted().body(SuccessReponseDTO.builder()
                                .statusCode(202)
                                .message("Đã đưa yêu cầu tạo truyện tranh AI vào hàng đợi")
                                .data(ticket)
                                .build());
        }
}
