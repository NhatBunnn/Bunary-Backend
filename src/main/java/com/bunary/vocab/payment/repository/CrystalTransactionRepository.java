package com.bunary.vocab.payment.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.payment.model.CrystalTransaction;

@Repository
public interface CrystalTransactionRepository extends JpaRepository<CrystalTransaction, Long> {

    List<CrystalTransaction> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
