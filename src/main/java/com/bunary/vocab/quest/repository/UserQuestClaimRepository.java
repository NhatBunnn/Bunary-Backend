package com.bunary.vocab.quest.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.quest.model.UserQuestClaim;

@Repository
public interface UserQuestClaimRepository extends JpaRepository<UserQuestClaim, Long> {

    boolean existsByUserIdAndQuestCodeAndPeriodKey(UUID userId, String questCode, String periodKey);

    List<UserQuestClaim> findByUserIdAndPeriodKeyIn(UUID userId, List<String> periodKeys);
}
