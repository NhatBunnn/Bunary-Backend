package com.bunary.vocab.ai.service;

import java.util.UUID;
import java.util.function.BiFunction;

import com.bunary.vocab.ai.dto.response.AiQueueTicketResponse;
import com.bunary.vocab.ai.model.AiTicketType;

public interface IAiQueueService {

    /**
     * Đăng ký hàm xử lý nền cho từng loại tác vụ AI.
     */
    void registerHandler(AiTicketType type, BiFunction<UUID, String, Object> handler);

    /**
     * Đẩy một yêu cầu AI vào hàng đợi Redis và trả về thông tin vé chờ ngay lập tức.
     */
    AiQueueTicketResponse enqueue(UUID userId, AiTicketType type, Object payload);

    /**
     * Lấy trạng thái / kết quả hiện tại của vé chờ (chỉ chủ sở hữu mới được xem).
     */
    AiQueueTicketResponse getTicket(String ticketId, UUID userId);
}
