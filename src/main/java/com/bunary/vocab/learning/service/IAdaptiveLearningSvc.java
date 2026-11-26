package com.bunary.vocab.learning.service;

import java.util.List;
import java.util.UUID;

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

public interface IAdaptiveLearningSvc {

    /**
     * Lấy dữ liệu phân tích chẩn đoán trí nhớ 3 màu (X-quang) của bộ từ vựng
     */
    MemoryDiagnosticResDTO getMemoryDiagnostics(Long wordSetId);

    /**
     * Nộp kết quả tương tác từ vựng (tính toán cập nhật SM-2)
     */
    UserWordProgressResDTO submitWordReview(Long wordSetId, Sm2ReviewReqDTO req);

    /**
     * Lấy danh sách từ vựng đến hạn cần ôn tập hôm nay
     */
    List<UserWordProgressResDTO> getWordsDueForReview(Long wordSetId);

    /**
     * Lấy tiến trình lộ trình 3 chặng của học viên trong bộ từ
     */
    UserWordSetRoadmapProgressResDTO getRoadmapProgress(Long wordSetId);

    /**
     * Cập nhật tiến trình lộ trình 3 chặng & kỷ lục đua top
     */
    UserWordSetRoadmapProgressResDTO updateRoadmapProgress(Long wordSetId, RoadmapUpdateReqDTO req);

    /**
     * Khởi tạo phiên học 1 lần (chống replay/tua nhanh; tự random đề cho Trạm 3)
     */
    StartLearningSessionResDTO startLearningSession(StartLearningSessionReqDTO req);

    /**
     * Nộp bài Trạm 3 để Backend tự chấm điểm, tự tính thời gian & cập nhật tốt
     * nghiệp
     */
    SubmitStage3ResDTO submitStage3Test(Long wordSetId, SubmitStage3ReqDTO req);

    /**
     * Lấy bảng vàng Top 5 cao thủ giải đề Trạm 3 nhanh nhất
     */
    List<LeaderboardItemResDTO> getLeaderboard(Long wordSetId);

    /**
     * Lấy truyện AI Storyteller đã cache cho bộ từ
     */
    AiStoryResDTO getStory(Long wordSetId);

    /**
     * Sinh mới truyện tranh 9 cảnh + ảnh lưới 3x3 bằng Cloudflare Workers AI (Kimi
     * K2.7 + FLUX.2)
     */
    AiStoryResDTO generateStory(Long wordSetId, GenerateStoryReqDTO req);

    AiStoryResDTO generateStoryForUser(UUID userId, Long wordSetId, GenerateStoryReqDTO req);
}
