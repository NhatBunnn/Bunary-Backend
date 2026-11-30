package com.bunary.vocab.payment.service;

import java.util.List;

import com.bunary.vocab.user.model.User;
import com.bunary.vocab.payment.dto.response.CrystalPackageResDTO;
import com.bunary.vocab.payment.dto.response.CrystalTransactionResDTO;
import com.bunary.vocab.payment.dto.response.PaymentOrderResDTO;
import com.bunary.vocab.payment.model.enums.CrystalTransactionType;

public interface ICrystalService {

    List<CrystalPackageResDTO> getActivePackages();

    Long getCrystalBalance();

    List<CrystalTransactionResDTO> getTransactions();

    List<PaymentOrderResDTO> getOrders();

    void addCrystal(User user, int amount, CrystalTransactionType type, String referenceId, String description);
}
