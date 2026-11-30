package com.bunary.vocab.payment.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.payment.dto.response.CrystalPackageResDTO;
import com.bunary.vocab.payment.dto.response.CrystalTransactionResDTO;
import com.bunary.vocab.payment.dto.response.PaymentOrderResDTO;
import com.bunary.vocab.payment.model.CrystalPackage;
import com.bunary.vocab.payment.model.CrystalTransaction;
import com.bunary.vocab.payment.model.PaymentOrder;
import com.bunary.vocab.payment.model.enums.CrystalTransactionType;
import com.bunary.vocab.payment.repository.CrystalPackageRepository;
import com.bunary.vocab.payment.repository.CrystalTransactionRepository;
import com.bunary.vocab.payment.repository.PaymentOrderRepository;
import com.bunary.vocab.user.repository.UserRepository;
import com.bunary.vocab.security.SecurityUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CrystalService implements ICrystalService {

    private final UserRepository userRepository;
    private final CrystalTransactionRepository crystalTransactionRepo;
    private final CrystalPackageRepository crystalPackageRepo;
    private final PaymentOrderRepository paymentOrderRepo;
    private final SecurityUtil securityUtil;

    @Override
    @Transactional
    public void addCrystal(User user, int amount, CrystalTransactionType type, String referenceId, String description) {
        if (amount <= 0) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }
        long currentBalance = user.getCrystalBalance() != null ? user.getCrystalBalance() : 0L;
        long newBalance = currentBalance + amount;
        user.setCrystalBalance(newBalance);
        userRepository.save(user);

        CrystalTransaction transaction = CrystalTransaction.builder()
                .user(user)
                .amount(amount)
                .balanceAfter(newBalance)
                .type(type)
                .referenceId(referenceId)
                .description(description)
                .build();
        crystalTransactionRepo.save(transaction);
        log.info("Cộng {} Crystal cho user {} (balance mới: {}). Ref: {}", amount, user.getId(), newBalance, referenceId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CrystalPackageResDTO> getActivePackages() {
        return crystalPackageRepo.findByIsActiveTrueOrderByPriceAsc().stream()
                .map(this::mapToPackageDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Long getCrystalBalance() {
        UUID userId = securityUtil.getCurrentUserId();
        return userRepository.findById(userId)
                .map(User::getCrystalBalance)
                .orElse(0L);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CrystalTransactionResDTO> getTransactions() {
        UUID userId = securityUtil.getCurrentUserId();
        return crystalTransactionRepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToTransactionDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentOrderResDTO> getOrders() {
        UUID userId = securityUtil.getCurrentUserId();
        return paymentOrderRepo.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToOrderDTO)
                .toList();
    }

    private CrystalPackageResDTO mapToPackageDTO(CrystalPackage pkg) {
        return CrystalPackageResDTO.builder()
                .id(pkg.getId())
                .name(pkg.getName())
                .crystalAmount(pkg.getCrystalAmount())
                .price(pkg.getPrice())
                .isActive(pkg.getIsActive())
                .build();
    }

    private CrystalTransactionResDTO mapToTransactionDTO(CrystalTransaction tx) {
        return CrystalTransactionResDTO.builder()
                .id(tx.getId())
                .amount(tx.getAmount())
                .balanceAfter(tx.getBalanceAfter())
                .type(tx.getType().name())
                .referenceId(tx.getReferenceId())
                .description(tx.getDescription())
                .createdAt(tx.getCreatedAt())
                .build();
    }

    private PaymentOrderResDTO mapToOrderDTO(PaymentOrder order) {
        return PaymentOrderResDTO.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .packageName(order.getCrystalPackage().getName())
                .amount(order.getAmount())
                .crystalAmount(order.getCrystalAmount())
                .status(order.getStatus().name())
                .gateway(order.getGateway())
                .paidAt(order.getPaidAt())
                .createdAt(order.getCreatedAt())
                .build();
    }
}
