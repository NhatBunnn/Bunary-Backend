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
 * Tầng 1 kiểm duyệt tự động (0 token AI): kiểm tra logic tối thiểu, chống spam
 * và lọc từ cấm.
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
            // Vietnamese profanity
            "dm", "đm", "dmm", "đmm", "đmmm", "đmcs", "đcm", "dcm",
            "vcl", "vkl", "vl", "vcc", "vcll", "vãi lồn", "vãi cả lồn",
            "cc", "cl", "clm", "clgt", "clmm", "clmn",
            "địt", "dit", "đụ", "du", "đụ má", "đụ mẹ", "đụ cha",
            "lồn", "lon", "lồ n", "lol", "loz", "l0n",
            "cặc", "cac", "cak", "buồi", "buoi", "buồi thúi",
            "đéo", "deo", "đếch", "dech", "đách",
            "đĩ", "di", "đĩ mẹ", "con đĩ", "đĩ chó",
            "chó đẻ", "chó má", "súc vật", "súc sinh",
            "ngu lol", "ngu lồn", "ngu như chó", "óc chó",
            "não chó", "não tàn", "thằng ngu", "con ngu",
            "mất dạy", "khốn nạn", "khốn kiếp", "vô học",
            "chết mẹ", "chết tiệt", "mẹ kiếp", "tổ sư",
            "đồ chó", "đồ khốn", "đồ súc vật",

            // English profanity
            "motherfucker",
            "bullshit", "bitch", "bitches",
            "asshole", "arsehole", "bastard", "dick",
            "dickhead", "pussy", "cock", "cocksucker",
            "cunt", "slut", "whore", "twat",
            "damn", "goddamn", "son of a bitch",
            "jackass", "dumbass", "dipshit", "prick",

            // Sexual content / 18+
            "porn", "porno", "pornography", "xxx",
            "sex", "sexy", "nude", "nudes",
            "naked", "hentai", "nsfw", "erotic",
            "blowjob", "handjob", "orgasm", "masturbate",
            "masturbation", "cum", "sperm", "penis",
            "vagina", "vulva", "anal", "bdsm",
            "onlyfans", "jav", "uncensored",
            "adult content", "18+", "sex chat",
            "sex video", "sex clip",

            // Gambling / betting
            "casino", "gambling", "betting", "bet",
            "cá độ", "ca do", "lô đề", "lo de",
            "tài xỉu", "tai xiu", "xóc đĩa", "xoc dia",
            "đánh bạc", "danh bac", "nhà cái", "nha cai",
            "soi kèo", "soi keo", "kèo bóng", "keo bong",
            "đánh đề", "danh de", "chơi bạc", "choi bac",
            "slot game", "jackpot", "roulette", "poker",

            // Drugs
            "ma túy", "ma tuy", "cần sa", "can sa",
            "cocaine", "heroin", "meth", "amphetamine",
            "ketamine", "mdma", "thuốc lắc", "thuoc lac",
            "đá", "ke", "cỏ mỹ", "co my",

            // Spam / scam
            "lừa đảo", "lua dao", "scam", "phishing",
            "kiếm tiền nhanh", "kiem tien nhanh",
            "kiếm tiền online", "kiem tien online",
            "việc nhẹ lương cao", "viec nhe luong cao",
            "nhận tiền miễn phí", "nhan tien mien phi",
            "click vào link", "click here",
            "free money", "make money fast",
            "investment guaranteed", "double your money");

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
