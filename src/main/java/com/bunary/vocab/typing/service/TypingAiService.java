package com.bunary.vocab.typing.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.bunary.vocab.ai.service.impl.LlmClientService;
import com.bunary.vocab.typing.dto.TypingAiGenerateRequest;
import com.bunary.vocab.typing.dto.TypingAiGenerateResponse;
import com.bunary.vocab.typing.dto.TypingSentenceDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TypingAiService {

    private final LlmClientService llmClientService;
    private final ObjectMapper objectMapper;

    public TypingAiGenerateResponse generateSentences(TypingAiGenerateRequest req) {
        String topicTitle = safe(req.getTopicTitle());
        String lessonTitle = safe(req.getLessonTitle());
        if (topicTitle.isEmpty() && lessonTitle.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập tên chủ đề hoặc tên bài học.");
        }

        int count = req.getCount() != null ? req.getCount() : 5;
        if (count < 2) count = 2;
        if (count > 15) count = 15;

        String cefr = safe(req.getCefr()).isEmpty() ? "A2" : safe(req.getCefr()).toUpperCase();
        String topicVi = safe(req.getTopicVi());
        String extraPrompt = safe(req.getExtraPrompt());

        String systemPrompt = "You are an expert English curriculum designer for Vietnamese learners. "
                + "Output ONLY a single valid JSON object with key `sentences` containing an array of sentence items.";

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append(String.format("Hãy tạo đúng %d câu tiếng Anh tự nhiên để luyện gõ & phản xạ cho bài học sau:\n", count));
        if (!topicTitle.isEmpty()) userPrompt.append("- Chủ đề (Topic): ").append(topicTitle);
        if (!topicVi.isEmpty()) userPrompt.append(" (").append(topicVi).append(")");
        userPrompt.append("\n");
        if (!lessonTitle.isEmpty()) userPrompt.append("- Tên bài học (Lesson): ").append(lessonTitle).append("\n");
        userPrompt.append("- Trình độ CEFR: ").append(cefr).append("\n");
        if (!extraPrompt.isEmpty()) userPrompt.append("- Yêu cầu bổ sung: ").append(extraPrompt).append("\n");

        userPrompt.append("""
                
                BẮT BUỘC mỗi phần tử trong mảng `sentences` phải tuân thủ chính xác các key sau:
                - `order`: số thứ tự 1, 2, 3...
                - `partNumber`: số đoạn 1, 2 hoặc 3 (nếu tạo >= 9 câu thì chia đều thành 3 đoạn; nếu ít hơn thì để 1).
                - `en`: Câu tiếng Anh chuẩn, tự nhiên, đúng trình độ CEFR (kết thúc bằng dấu chấm hoặc dấu hỏi).
                - `vi`: Nghĩa tiếng Việt tự nhiên, sát ngữ cảnh.
                - `context`: Mô tả ngắn gọn ngữ cảnh sử dụng câu này bằng tiếng Việt (VD: "Đặt phòng tại quầy lễ tân").
                - `chunk`: Cụm từ/collocation/cấu trúc đắt giá nhất nằm NGUYÊN VĂN (khớp chính xác chuỗi con) bên trong `en` (VD: "would like to book").
                - `note`: Giải thích ngắn gọn 1-2 câu bằng tiếng Việt về cách dùng hoặc ngữ pháp của `chunk`.
                - `grammarTitle`: Tên chủ điểm ngữ pháp liên quan nếu có (VD: "Câu bị động", "Thì hiện tại hoàn thành", "Đảo ngữ").
                - `alternatives`: Mảng gồm 3-4 câu tiếng Anh đồng nghĩa/tương đương cũng được chấp nhận khi dịch từ `vi` (VD: ["Our flight was delayed two hours.", "Our flight has been delayed for two hours."]).
                """);

        String rawJson = llmClientService.generateJson(systemPrompt, userPrompt.toString(), 0.6, 8000, 60);
        return parseResponse(rawJson);
    }

    private TypingAiGenerateResponse parseResponse(String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode arr = root.isArray() ? root : root.path("sentences");
            if (!arr.isArray() || arr.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI không trả về danh sách câu hợp lệ.");
            }

            List<TypingSentenceDTO> list = new ArrayList<>();
            int idx = 1;
            for (JsonNode item : arr) {
                String en = item.path("en").asText("").trim();
                String vi = item.path("vi").asText("").trim();
                if (en.isEmpty() || vi.isEmpty()) continue;

                List<String> alts = new ArrayList<>();
                JsonNode altNode = item.path("alternatives");
                if (altNode.isArray()) {
                    for (JsonNode a : altNode) {
                        String val = a.asText("").trim();
                        if (!val.isEmpty() && !val.equalsIgnoreCase(en)) {
                            alts.add(val);
                        }
                    }
                }

                list.add(TypingSentenceDTO.builder()
                        .order(idx)
                        .partNumber(item.path("partNumber").asInt(1))
                        .partTitle(item.path("partTitle").asText("").trim())
                        .en(en)
                        .vi(vi)
                        .context(item.path("context").asText("").trim())
                        .chunk(item.path("chunk").asText("").trim())
                        .note(item.path("note").asText("").trim())
                        .grammarStt(item.path("grammarStt").asText("").trim())
                        .grammarTitle(item.path("grammarTitle").asText("").trim())
                        .alternatives(alts)
                        .build());
                idx++;
            }

            if (list.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI trả về danh sách câu rỗng.");
            }

            return TypingAiGenerateResponse.builder().sentences(list).build();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse AI typing sentences JSON: {}", rawJson, e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không thể đọc dữ liệu từ AI. Vui lòng thử lại.");
        }
    }

    private String safe(String val) {
        return val == null ? "" : val.trim();
    }
}
