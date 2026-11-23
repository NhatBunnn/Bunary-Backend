package com.bunary.vocab.payment.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bunary.vocab.payment.model.CrystalPackage;

@Repository
public interface CrystalPackageRepository extends JpaRepository<CrystalPackage, Long> {

    List<CrystalPackage> findByIsActiveTrueOrderByPriceAsc();
}
