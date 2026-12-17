package com.bunary.vocab.changelog.config;

import java.time.LocalDate;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.changelog.model.ChangelogItem;
import com.bunary.vocab.changelog.model.ChangelogItemType;
import com.bunary.vocab.changelog.model.ChangelogRelease;
import com.bunary.vocab.changelog.repository.ChangelogReleaseRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChangelogDataSeeder implements CommandLineRunner {

    private final ChangelogReleaseRepository releaseRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (releaseRepository.count() > 0) {
            return;
        }

        log.info("Seeding initial Bunary changelog releases...");

        ChangelogRelease r1 = createRelease(
                "v2.4.0",
                "Lộ trình Ngữ pháp tương tác & Lịch học cá nhân hóa",
                "Ra mắt bản đồ lộ trình ngữ pháp trực quan theo cấp độ cùng hệ thống lập lịch ôn tập thông minh dựa trên đường cong quên lãng.",
                "<p>Bản cập nhật <strong>v2.4.0</strong> tập trung vào việc giúp người học xây dựng nền tảng ngữ pháp vững chắc và duy trì thói quen ôn tập mỗi ngày.</p><ul><li><strong>Lộ trình Ngữ pháp:</strong> Hệ thống bài học trực quan kèm bài tập tương tác đa chế độ.</li><li><strong>Study Plan:</strong> Tự động nhắc nhở và tính toán số từ cần ôn mỗi ngày.</li></ul>",
                LocalDate.of(2026, 12, 10),
                true,
                List.of(
                        item(ChangelogItemType.FEATURE, "Thêm trang Lộ trình Ngữ pháp với bài tập thực hành tương tác cho từng chủ điểm.", 0),
                        item(ChangelogItemType.FEATURE, "Ra mắt Lịch học (Study Plan) giúp đặt mục tiêu số từ mỗi ngày và nhắc nhở tiến độ.", 1),
                        item(ChangelogItemType.IMPROVEMENT, "Tối ưu tốc độ tải danh sách bộ từ vựng và cải thiện giao diện thẻ trên màn hình nhỏ.", 2),
                        item(ChangelogItemType.FIX, "Khắc phục lỗi không cập nhật ngay chuỗi streak sau khi hoàn thành bài kiểm tra nhanh.", 3)
                )
        );

        ChangelogRelease r2 = createRelease(
                "v2.3.0",
                "Học qua Video YouTube & BunSnap AI",
                "Học từ vựng tự nhiên qua phụ đề song ngữ từ video YouTube và chụp ảnh vật thể xung quanh để nhận diện từ mới.",
                "<p>Học tiếng Anh qua ngữ cảnh thực tế với <strong>Học qua Video</strong> và <strong>BunSnap AI</strong>.</p>",
                LocalDate.of(2026, 11, 24),
                false,
                List.of(
                        item(ChangelogItemType.FEATURE, "Thêm tính năng Học qua Video với phụ đề tương tác, click vào từ để tra nghĩa và lưu thẻ.", 0),
                        item(ChangelogItemType.FEATURE, "Nâng cấp BunSnap hỗ trợ nhận diện nhiều vật thể trong cùng một khung hình.", 1),
                        item(ChangelogItemType.IMPROVEMENT, "Cải thiện độ chính xác phát âm giọng Anh - Mỹ và Anh - Anh trong trang Từ điển.", 2)
                )
        );

        ChangelogRelease r3 = createRelease(
                "v2.2.1",
                "Cập nhật Cửa hàng & Nhiệm vụ tuần",
                "Bổ sung vật phẩm trang trí hồ sơ mới, cân bằng phần thưởng Crystal và tối ưu hiệu năng bảng xếp hạng.",
                "<p>Nâng cấp trải nghiệm Gamification với bộ khung avatar và hiệu ứng hồ sơ mới.</p>",
                LocalDate.of(2026, 11, 8),
                false,
                List.of(
                        item(ChangelogItemType.IMPROVEMENT, "Làm mới giao diện Cửa hàng với hiệu ứng xem trước khung avatar và danh hiệu.", 0),
                        item(ChangelogItemType.IMPROVEMENT, "Thêm đồng hồ đếm ngược thời gian làm mới nhiệm vụ hằng ngày.", 1),
                        item(ChangelogItemType.FIX, "Sửa lỗi hiển thị sai thứ hạng khi có nhiều người dùng cùng điểm XP.", 2)
                )
        );

        releaseRepository.saveAll(List.of(r1, r2, r3));
    }

    private ChangelogRelease createRelease(
            String version,
            String title,
            String summary,
            String contentHtml,
            LocalDate releaseDate,
            boolean isLatest,
            List<ChangelogItem> items) {
        ChangelogRelease release = ChangelogRelease.builder()
                .version(version)
                .title(title)
                .summary(summary)
                .contentHtml(contentHtml)
                .releaseDate(releaseDate)
                .isLatest(isLatest)
                .published(true)
                .build();
        items.forEach(i -> i.setRelease(release));
        release.getChanges().addAll(items);
        return release;
    }

    private ChangelogItem item(ChangelogItemType type, String text, int order) {
        return ChangelogItem.builder()
                .type(type)
                .text(text)
                .sortOrder(order)
                .build();
    }
}
