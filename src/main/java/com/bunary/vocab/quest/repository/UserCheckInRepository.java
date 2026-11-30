package com.bunary.vocab.quest.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bunary.vocab.quest.model.UserCheckIn;

public interface UserCheckInRepository extends JpaRepository<UserCheckIn, Long> {

    boolean existsByUserIdAndCheckinDate(UUID userId, LocalDate checkinDate);

    List<UserCheckIn> findByUserIdAndCheckinDateBetweenOrderByCheckinDateAsc(
            UUID userId, LocalDate startDate, LocalDate endDate);
}
