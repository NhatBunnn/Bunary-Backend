package com.bunary.vocab.wordset.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;

/**
 * Tầng 1 kiểm duyệt tự động (0 token AI): kiểm tra logic tối thiểu, chống spam và lọc từ cấm.
 */
@Service
public class WordSetModerationTier1Service {

    public static final int MIN_WORDS_REQUIRED = 10;
    private static final double MAX_DUPLICATE_RATIO = 0.30;

    private static final Pattern REPEATED_CHAR_PATTERN = Pattern.compile("(.)\\1{4,}");
    private static final Pattern URL_PATTERN = Pattern.compile(
            "(?i)(https?://|www\\.|\\b[a-z0-9-]+\\.(com|net|org|vn|io|xyz|top|club)\\b)");
    private static final Pattern ONLY_SYMBOLS_OR_DIGITS = Pattern.compile("^[\\d\\p{Punct}\\s]+$");

    private static final Set<String> BANNED_KEYWORDS = Set.of(
            "dm", "đm", "vcl", "vkl", "vl", "cc", "clm", "clgt", "địt", "dit", "lồn", "lon",
            "cặc", "cac", "buồi", "buoi", "đéo", "deo", "chó đẻ", "súc vật", "ngu lol",
            "fuck", "fucking", "shit", "bitch", "asshole", "bastard", "dick", "pussy",
            "porn", "xxx", "sex", "nude", "hentai", "casino", "cá độ", "lô đề", "tài xỉu"
    );

    public record WordCheckItem(String term, String meaning, String example) {
    }

    public void validate(String title, String description, List<WordCheckItem> words) {
        String cleanTitle = normalize(title);
        if (cleanTitle.length() < 2) {
            throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                    "Tiêu đề bộ từ vựng phải có ít nhất 2 ký tự.");
        }
        if (isSpamText(cleanTitle) || ONLY_SYMBOLS_OR_DIGITS.matcher(cleanTitle).matches()) {
            throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                    "Tiêu đề bộ từ vựng không hợp lệ hoặc có dấu hiệu spam.");
        }
        checkProhibitedContent(cleanTitle, "Tiêu đề");

        String cleanDesc = normalize(description);
        if (!cleanDesc.isEmpty()) {
            if (isSpamText(cleanDesc)) {
                throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                        "Mô tả bộ từ vựng chứa ký tự lặp bất thường.");
            }
            checkProhibitedContent(cleanDesc, "Mô tả");
        }

        if (words == null || words.size() < MIN_WORDS_REQUIRED) {
            throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                    String.format("Bộ từ vựng phải có ít nhất %d từ vựng để đảm bảo chất lượng.", MIN_WORDS_REQUIRED));
        }

        Set<String> uniqueTerms = new HashSet<>();
        int duplicateCount = 0;

        for (int i = 0; i < words.size(); i++) {
            WordCheckItem w = words.get(i);
            int index = i + 1;
            String term = normalize(w.term());
            String meaning = normalize(w.meaning());
            String example = normalize(w.example());

            if (term.isEmpty() || meaning.isEmpty()) {
                throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                        String.format("Từ thứ %d không được để trống từ vựng hoặc nghĩa.", index));
            }
            if (ONLY_SYMBOLS_OR_DIGITS.matcher(term).matches() || ONLY_SYMBOLS_OR_DIGITS.matcher(meaning).matches()) {
                throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                        String.format("Từ thứ %d chứa nội dung không hợp lệ (chỉ có số hoặc ký tự đặc biệt).", index));
            }
            if (isSpamText(term) || isSpamText(meaning)) {
                throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                        String.format("Từ thứ %d có dấu hiệu spam ký tự lặp.", index));
            }

            checkProhibitedContent(term, "Từ thứ " + index);
            checkProhibitedContent(meaning, "Nghĩa của từ thứ " + index);
            if (!example.isEmpty()) {
                checkProhibitedContent(example, "Ví dụ của từ thứ " + index);
            }

            String termKey = term.toLowerCase(Locale.ROOT);
            if (!uniqueTerms.add(termKey)) {
                duplicateCount++;
            }
        }

        double duplicateRatio = (double) duplicateCount / words.size();
        if (duplicateRatio > MAX_DUPLICATE_RATIO) {
            throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                    "Bộ từ vựng có quá nhiều từ bị trùng lặp (vượt quá 30%).");
        }
    }

    private void checkProhibitedContent(String text, String fieldLabel) {
        if (URL_PATTERN.matcher(text).find()) {
            throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                    fieldLabel + " không được chứa đường dẫn hoặc quảng cáo.");
        }

        String lower = text.toLowerCase(Locale.ROOT);
        String padded = " " + lower.replaceAll("[^\\p{L}\\p{N}]+", " ") + " ";
        for (String banned : BANNED_KEYWORDS) {
            if (padded.contains(" " + banned + " ")) {
                throw new ApiException(ErrorCode.WORDSET_MODERATION_INVALID,
                        fieldLabel + " chứa từ ngữ không phù hợp với cộng đồng.");
            }
        }
    }

    private boolean isSpamText(String text) {
        return REPEATED_CHAR_PATTERN.matcher(text).find();
    }

    private String normalize(String input) {
        return input == null ? "" : input.trim();
    }
}

