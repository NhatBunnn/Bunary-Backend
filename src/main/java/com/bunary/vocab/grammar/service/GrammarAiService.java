package com.bunary.vocab.grammar.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.bunary.vocab.ai.service.impl.LlmClientService;
import com.bunary.vocab.grammar.dto.GrammarAiExercisesRequest;
import com.bunary.vocab.grammar.dto.GrammarAiExercisesResponse;
import com.bunary.vocab.grammar.dto.GrammarAiTheoryRequest;
import com.bunary.vocab.grammar.dto.GrammarAiTheoryResponse;
import com.bunary.vocab.grammar.dto.GrammarSectionDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class GrammarAiService {

    private final LlmClientService llmClientService;
    private final ObjectMapper objectMapper;

    private static final String THEORY_SAMPLE_SCHEMA = """
            {
              "intro": "Tóm tắt ngắn gọn 1-2 câu bằng tiếng Việt về chủ điểm ngữ pháp này.",
              "formula": "Công thức tổng quát ngắn gọn (nếu có, không thì để chuỗi rỗng)",
              "sections": [
                {
                  "key": "definition",
                  "badge": "Phần 1",
                  "title": "Thì hiện tại đơn là gì?",
                  "blocks": [
                    { "type": "paragraph", "html": "Giải thích khái niệm rõ ràng, dễ hiểu bằng tiếng Việt." },
                    { "type": "heading", "level": 2, "text": "Hiểu qua ví dụ" },
                    { "type": "example", "en": "I drink coffee every morning.", "vi": "Tôi uống cà phê mỗi buổi sáng." },
                    { "type": "paragraph", "html": "Giải thích ngắn cho ví dụ trên." }
                  ]
                },
                {
                  "key": "nature",
                  "badge": "Phần 2",
                  "title": "Bản chất & Ý nghĩa cốt lõi",
                  "blocks": [
                    { "type": "paragraph", "html": "Tổng quan bản chất sử dụng." },
                    { "type": "heading", "level": 2, "text": "1. Trường hợp/Khía cạnh thứ nhất" },
                    { "type": "example", "en": "He goes to the gym every day.", "vi": "Anh ấy đi tập gym mỗi ngày." },
                    { "type": "note", "html": "Điểm cốt lõi cần nhớ..." }
                  ]
                },
                {
                  "key": "formula",
                  "badge": "Phần 3",
                  "title": "Công thức & Quy tắc biến đổi",
                  "blocks": [
                    { "type": "heading", "level": 2, "text": "A. Cấu trúc câu" },
                    {
                      "type": "table",
                      "headers": ["Dạng câu", "Công thức"],
                      "rows": [
                        ["Khẳng định (+)", "S + V(s/es) + O"],
                        ["Phủ định (-)", "S + do/does + not + V(nguyên mẫu) + O"],
                        ["Nghi vấn (?)", "Do/Does + S + V(nguyên mẫu) + O?"]
                      ]
                    },
                    { "type": "divider" },
                    { "type": "example", "en": "She likes music.", "vi": "Cô ấy thích âm nhạc." },
                    { "type": "note", "html": "Lưu ý lỗi sai thường gặp..." }
                  ]
                },
                {
                  "key": "recognition",
                  "badge": "Phần 4",
                  "title": "Dấu hiệu nhận biết",
                  "blocks": [
                    {
                      "type": "table",
                      "headers": ["Từ / Cụm từ", "Nghĩa"],
                      "rows": [
                        ["Always", "Luôn luôn"],
                        ["Every day", "Mỗi ngày"]
                      ]
                    },
                    { "type": "note", "html": "Lưu ý về ngữ cảnh sử dụng." }
                  ]
                },
                {
                  "key": "usage",
                  "badge": "Phần 5",
                  "title": "Các cách sử dụng phổ biến",
                  "blocks": [
                    { "type": "heading", "level": 2, "text": "1. Cách dùng 1" },
                    { "type": "paragraph", "html": "Mô tả chi tiết..." },
                    { "type": "example", "en": "The Sun rises in the east.", "vi": "Mặt Trời mọc ở hướng Đông." },
                    { "type": "note", "html": "So sánh hoặc lưu ý mở rộng." }
                  ]
                }
              ]
            }
            """;

    public GrammarAiTheoryResponse generateTheory(GrammarAiTheoryRequest req) {
        String topicEn = safeTrim(req.getTopicEn());
        String topicVi = safeTrim(req.getTopicVi());
        if (topicEn.isEmpty() && topicVi.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập tên chủ điểm ngữ pháp (Tiếng Việt hoặc Tiếng Anh).");
        }

        String level = safeTrim(req.getLevel()).isEmpty() ? "A1-B1" : safeTrim(req.getLevel());
        String formulaHint = safeTrim(req.getFormula());
        String extraPrompt = safeTrim(req.getExtraPrompt());

        String systemPrompt = "You are an expert English-Vietnamese grammar curriculum designer. "
                + "Output ONLY a single valid JSON object matching the exact block schema provided. "
                + "All explanations, titles, notes, and table headers must be written in clear, natural, pedagogical Vietnamese, "
                + "while English examples remain in accurate, natural English.";

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Hãy biên soạn bài giảng LÝ THUYẾT ngữ pháp tiếng Anh chi tiết cho chủ điểm sau:\n");
        if (!topicVi.isEmpty()) userPrompt.append("- Tên Tiếng Việt: ").append(topicVi).append("\n");
        if (!topicEn.isEmpty()) userPrompt.append("- Tên Tiếng Anh: ").append(topicEn).append("\n");
        userPrompt.append("- Trình độ mục tiêu: ").append(level).append("\n");
        if (!formulaHint.isEmpty()) userPrompt.append("- Công thức gợi ý: ").append(formulaHint).append("\n");
        if (!extraPrompt.isEmpty()) userPrompt.append("- Yêu cầu bổ sung từ Admin: ").append(extraPrompt).append("\n");

        userPrompt.append("\nYêu cầu cấu trúc JSON đầu ra:\n")
                .append("1. Tự quyết định số lượng phần (`sections`) hợp lý nhất tùy theo độ rộng và tính chất của chủ điểm ngữ pháp (KHÔNG cố định số phần; tùy bài mà chia 3, 4, 5, 6 hoặc nhiều phần hơn nếu cần để truyền tải trọn vẹn kiến thức). Sắp xếp các phần theo mạch sư phạm logic (ví dụ: Khái niệm, Bản chất/Phân loại, Công thức/Quy tắc biến đổi, Dấu hiệu nhận biết, Các cách dùng chi tiết, Trường hợp đặc biệt/Ngoại lệ, So sánh dễ nhầm lẫn & Lỗi sai thường gặp...). Mỗi section cần có `key` duy nhất, `badge` dạng \"Phần 1\", \"Phần 2\"... và `title` rõ ràng.\n")
                .append("2. Chỉ sử dụng các block type hợp lệ sau trong mảng `blocks` của mỗi section:\n")
                .append("   - `paragraph`: { \"type\": \"paragraph\", \"html\": \"...\" } (có thể dùng thẻ <strong>, <em>)\n")
                .append("   - `heading`: { \"type\": \"heading\", \"level\": 2, \"text\": \"...\" }\n")
                .append("   - `example`: { \"type\": \"example\", \"en\": \"...\", \"vi\": \"...\" }\n")
                .append("   - `table`: { \"type\": \"table\", \"headers\": [...], \"rows\": [[...], ...] }\n")
                .append("   - `note`: { \"type\": \"note\", \"html\": \"...\" }\n")
                .append("   - `divider`: { \"type\": \"divider\" }\n")
                .append("   - `list`: { \"type\": \"list\", \"ordered\": false, \"items\": [\"...\"] }\n")
                .append("3. YÊU CẦU ĐỘ CHI TIẾT CAO (KHÔNG viết sơ sài, KHÔNG tóm tắt qua loa): mỗi section phải thật đầy đặn và thực chất (thường gồm nhiều block kết hợp: giải thích cặn kẽ bằng `paragraph`, chia từng ý nhỏ/trường hợp bằng `heading`, tối thiểu 2–3 ví dụ `example` tự nhiên kèm giải thích cụ thể cho từng quy tắc/cách dùng, `table` đầy đủ cho công thức/chia từ/dấu hiệu/so sánh, `list` liệt kê quy tắc hoặc trường hợp ngoại lệ, và `note` cảnh báo lỗi sai phổ biến hoặc bẫy hay gặp trong bài thi).\n")
                .append("4. Tham khảo cấu trúc JSON mẫu dưới đây (KHÔNG sao chép nội dung Thì hiện tại đơn nếu chủ điểm yêu cầu là chủ điểm khác, hãy áp dụng cấu trúc tương tự cho đúng chủ điểm được yêu cầu):\n")
                .append(THEORY_SAMPLE_SCHEMA);

        String rawJson = llmClientService.generateJson(systemPrompt, userPrompt.toString(), 0.5, 12000, 60);
        return parseTheoryResponse(rawJson);
    }

    public GrammarAiExercisesResponse generateExercises(GrammarAiExercisesRequest req) {
        String topicEn = safeTrim(req.getTopicEn());
        String topicVi = safeTrim(req.getTopicVi());
        if (topicEn.isEmpty() && topicVi.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng nhập tên chủ điểm ngữ pháp (Tiếng Việt hoặc Tiếng Anh).");
        }

        int count = req.getCount() != null ? req.getCount() : 10;
        if (count < 3) count = 3;
        if (count > 20) count = 20;

        String level = safeTrim(req.getLevel()).isEmpty() ? "A1-B1" : safeTrim(req.getLevel());
        String formulaHint = safeTrim(req.getFormula());
        String extraPrompt = safeTrim(req.getExtraPrompt());

        String systemPrompt = "You are an English grammar exercise author. "
                + "Output ONLY a single valid JSON object with key `canonicalExercises` containing an array of exercise items.";

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append(String.format("Hãy tạo đúng %d câu bài tập gốc chuẩn (canonicalExercises) cho chủ điểm ngữ pháp sau:\n", count));
        if (!topicVi.isEmpty()) userPrompt.append("- Tên Tiếng Việt: ").append(topicVi).append("\n");
        if (!topicEn.isEmpty()) userPrompt.append("- Tên Tiếng Anh: ").append(topicEn).append("\n");
        userPrompt.append("- Trình độ: ").append(level).append("\n");
        if (!formulaHint.isEmpty()) userPrompt.append("- Công thức tham chiếu: ").append(formulaHint).append("\n");
        if (!extraPrompt.isEmpty()) userPrompt.append("- Yêu cầu bổ sung: ").append(extraPrompt).append("\n");

        userPrompt.append("""
                
                Mỗi phần tử trong `canonicalExercises` được hệ thống dùng để tự động sinh ra 4 chế độ luyện tập (Trắc nghiệm, Sửa lỗi, Điền từ, Sắp xếp câu), vì vậy BẮT BUỘC tuân thủ chính xác các key sau:
                - `id`: "q_1", "q_2", ...
                - `sentence`: Câu tiếng Anh hoàn chỉnh, đúng ngữ pháp, dài tối thiểu 5 từ (VD: "She drinks coffee every morning.").
                - `blankTarget`: Cụm từ/từ khóa chính xác nằm nguyên văn trong `sentence` (phân biệt hoa thường khớp đúng chuỗi con của `sentence`, VD: "drinks").
                - `errorWrong`: Một dạng viết SAI phổ biến của `blankTarget` dùng cho bài tập sửa lỗi (khác `blankTarget`, VD: "drink").
                - `distractors`: Mảng gồm đúng 3 đáp án NHIỄU sai ngữ pháp cho bài trắc nghiệm (VD: ["drink", "drinking", "is drink"]). Không trùng `blankTarget`.
                - `hint`: Gợi ý ngắn gọn bằng tiếng Việt cho bài điền từ (VD: "Chia động từ 'drink' với chủ ngữ số ít 'She'").
                - `explanation`: Giải thích ngắn gọn, dễ hiểu bằng tiếng Việt vì sao chọn `blankTarget`.
                
                Đa dạng hóa câu hỏi: bao gồm câu khẳng định, phủ định, nghi vấn, và các trường hợp hay nhầm lẫn của chủ điểm này.
                Trả về JSON dạng:
                {
                  "canonicalExercises": [ ... ]
                }
                """);

        String rawJson = llmClientService.generateJson(systemPrompt, userPrompt.toString(), 0.6, 4500, 45);
        return parseExercisesResponse(rawJson);
    }

    private GrammarAiTheoryResponse parseTheoryResponse(String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode sectionsNode = root.path("sections");
            if (!sectionsNode.isArray() || sectionsNode.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI không trả về danh sách sections hợp lệ.");
            }

            List<GrammarSectionDTO> sections = new ArrayList<>();
            int idx = 1;
            for (JsonNode secNode : sectionsNode) {
                JsonNode blocksNode = secNode.has("blocks") && secNode.get("blocks").isArray()
                        ? secNode.get("blocks")
                        : secNode.path("items");

                List<Map<String, Object>> items = new ArrayList<>();
                if (blocksNode.isArray()) {
                    for (JsonNode b : blocksNode) {
                        if (b.isObject()) {
                            Map<String, Object> map = objectMapper.convertValue(b, new TypeReference<Map<String, Object>>() {});
                            items.add(map);
                        }
                    }
                }

                String key = secNode.path("key").asText("").trim();
                if (key.isEmpty()) key = "part" + idx;
                String badge = secNode.path("badge").asText("").trim();
                if (badge.isEmpty()) badge = "Phần " + idx;
                String title = secNode.path("title").asText("").trim();
                if (title.isEmpty()) title = "Phần " + idx;

                sections.add(GrammarSectionDTO.builder()
                        .key(key)
                        .badge(badge)
                        .title(title)
                        .summary(secNode.path("summary").asText("").trim())
                        .items(items)
                        .build());
                idx++;
            }

            return GrammarAiTheoryResponse.builder()
                    .intro(root.path("intro").asText("").trim())
                    .formula(root.path("formula").asText("").trim())
                    .sections(sections)
                    .build();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse AI grammar theory JSON: {}", rawJson, e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không thể đọc dữ liệu lý thuyết từ AI. Vui lòng thử lại.");
        }
    }

    private GrammarAiExercisesResponse parseExercisesResponse(String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            JsonNode arrNode = root.isArray()
                    ? root
                    : (root.has("canonicalExercises") ? root.get("canonicalExercises")
                    : (root.has("exercises") ? root.get("exercises") : root.path("questions")));

            if (!arrNode.isArray() || arrNode.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI không trả về danh sách bài tập hợp lệ.");
            }

            List<Map<String, Object>> list = new ArrayList<>();
            int idx = 1;
            for (JsonNode item : arrNode) {
                if (!item.isObject()) continue;
                String sentence = item.path("sentence").asText("").trim();
                String blankTarget = item.path("blankTarget").asText("").trim();
                if (sentence.isEmpty() || blankTarget.isEmpty()) continue;

                Map<String, Object> map = new LinkedHashMap<>();
                String id = item.path("id").asText("").trim();
                map.put("id", id.isEmpty() ? "q_" + idx : id);
                map.put("sentence", sentence);
                map.put("tokens", Arrays.stream(sentence.split("\\s+")).filter(s -> !s.isEmpty()).toList());
                map.put("blankTarget", blankTarget);
                map.put("errorWrong", item.path("errorWrong").asText("").trim());

                List<String> distractors = new ArrayList<>();
                JsonNode distNode = item.path("distractors");
                if (distNode.isArray()) {
                    for (JsonNode d : distNode) {
                        String val = d.asText("").trim();
                        if (!val.isEmpty() && !val.equalsIgnoreCase(blankTarget)) {
                            distractors.add(val);
                        }
                    }
                }
                map.put("distractors", distractors);
                map.put("hint", item.path("hint").asText("").trim());
                map.put("explanation", item.path("explanation").asText("").trim());

                list.add(map);
                idx++;
            }

            if (list.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI trả về danh sách câu hỏi rỗng.");
            }

            return GrammarAiExercisesResponse.builder()
                    .canonicalExercises(list)
                    .build();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse AI grammar exercises JSON: {}", rawJson, e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Không thể đọc dữ liệu bài tập từ AI. Vui lòng thử lại.");
        }
    }

    private String safeTrim(String val) {
        return val == null ? "" : val.trim();
    }
}
