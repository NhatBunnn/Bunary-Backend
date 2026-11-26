package com.bunary.vocab.learning.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.learning.model.UserWordSetRoadmapProgress;

@Repository
public interface UserWordSetRoadmapProgressRepository extends JpaRepository<UserWordSetRoadmapProgress, Long>, JpaSpecificationExecutor<UserWordSetRoadmapProgress> {

    Optional<UserWordSetRoadmapProgress> findByUserIdAndWordSetId(UUID userId, Long wordSetId);

    /**
     * Lấy Top cao thủ xuất sắc nhất ở Trạm 3 cho Bảng Vàng Vinh Danh (Leaderboard)
     * Ưu tiên 1: Điểm số cao nhất
     * Ưu tiên 2: Thời gian hoàn thành ít nhất (nhanh nhất)
     */
    @Query("SELECT urp FROM UserWordSetRoadmapProgress urp " +
           "WHERE urp.wordSet.id = :wordSetId AND urp.stage3HighestScore > 0 " +
           "ORDER BY urp.stage3HighestScore DESC, urp.stage3DurationSeconds ASC")
    List<UserWordSetRoadmapProgress> findLeaderboardTopByWordSetId(
        @Param("wordSetId") Long wordSetId,
        Pageable pageable
    );

    long countByUserIdAndIsMasteredTrueAndMasteredAtGreaterThanEqualAndMasteredAtLessThan(
        UUID userId, Instant start, Instant end);
}
