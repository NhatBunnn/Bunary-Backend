package com.bunary.vocab.payment.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bunary.vocab.code.ErrorCode;
import com.bunary.vocab.exception.ApiException;
import com.bunary.vocab.user.model.User;
import com.bunary.vocab.payment.config.VNPayProperties;
import com.bunary.vocab.payment.dto.CreatePaymentResponse;
import com.bunary.vocab.payment.dto.VNPayIpnResponse;
import com.bunary.vocab.payment.gateway.PaymentGateway;
import com.bunary.vocab.payment.model.CrystalPackage;
import com.bunary.vocab.payment.model.PaymentOrder;
import com.bunary.vocab.payment.model.enums.CrystalTransactionType;
import com.bunary.vocab.payment.model.enums.PaymentStatus;
import com.bunary.vocab.payment.repository.CrystalPackageRepository;
import com.bunary.vocab.payment.repository.PaymentOrderRepository;
import com.bunary.vocab.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final CrystalPackageRepository crystalPackageRepo;
    private final PaymentOrderRepository paymentOrderRepo;
    private final UserRepository userRepository;
    private final PaymentGateway paymentGateway;
    private final CrystalService crystalService;
    private final VNPayProperties vnPayProperties;

    /**
     * Lấy danh sách các gói nạp Crystal đang hoạt động
     */
    public List<CrystalPackage> getActivePackages() {
        return crystalPackageRepo.findByIsActiveTrueOrderByPriceAsc();
    }

    /**
     * Tạo đơn hàng và lấy URL thanh toán VNPay
     */
    @Transactional
    public CreatePaymentResponse createPayment(UUID userId, Long packageId, String ipAddress) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));

        CrystalPackage pkg = crystalPackageRepo.findById(packageId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));

        if (!Boolean.TRUE.equals(pkg.getIsActive())) {
            throw new ApiException(ErrorCode.BAD_REQUEST);
        }

        // Sinh mã orderCode duy nhất
        String orderCode = "BNR" + System.currentTimeMillis() + ThreadLocalRandom.current().nextInt(1000, 10000);

        // Lưu đơn hàng với trạng thái PENDING
        PaymentOrder order = PaymentOrder.builder()
                .orderCode(orderCode)
                .user(user)
                .crystalPackage(pkg)
                .amount(pkg.getPrice())
                .crystalAmount(pkg.getCrystalAmount())
                .status(PaymentStatus.PENDING)
                .gateway("VNPAY")
                .build();
        paymentOrderRepo.save(order);

        // Gọi gateway tạo payment URL
        String paymentUrl = paymentGateway.createPaymentUrl(order, ipAddress);

        return CreatePaymentResponse.builder()
                .orderCode(orderCode)
                .paymentUrl(paymentUrl)
                .build();
    }

    /**
     * Xử lý webhook IPN ngầm từ VNPay (Instant Payment Notification)
     */
    @Transactional
    public VNPayIpnResponse handleVNPayIpn(Map<String, String> params) {
        // Bước 1: Kiểm tra chữ ký (Checksum)
        if (!paymentGateway.verifySignature(params)) {
            log.warn("VNPay IPN: Sai chữ ký checksum! Params: {}", params);
            return new VNPayIpnResponse("97", "Invalid Checksum");
        }

        // Bước 2: Lấy các tham số cần thiết
        String orderCode = params.get("vnp_TxnRef");
        String vnpAmountStr = params.get("vnp_Amount");
        String vnpResponseCode = params.get("vnp_ResponseCode");
        String vnpTransactionStatus = params.get("vnp_TransactionStatus");
        String vnpTransactionNo = params.get("vnp_TransactionNo");
        String vnpBankCode = params.get("vnp_BankCode");

        // Bước 3: Tìm đơn hàng bằng Pessimistic Lock để chống race condition
        Optional<PaymentOrder> orderOpt = paymentOrderRepo.findByOrderCodeForUpdate(orderCode);
        if (orderOpt.isEmpty()) {
            log.warn("VNPay IPN: Không tìm thấy đơn hàng với mã {}", orderCode);
            return new VNPayIpnResponse("01", "Order not Found");
        }
        PaymentOrder order = orderOpt.get();

        // Bước 4: Kiểm tra số tiền
        long vnpAmount = 0L;
        try {
            vnpAmount = (vnpAmountStr != null ? Long.parseLong(vnpAmountStr) : 0L) / 100;
        } catch (NumberFormatException e) {
            log.warn("VNPay IPN: vnp_Amount không hợp lệ: {}", vnpAmountStr);
            return new VNPayIpnResponse("04", "Invalid Amount");
        }
        if (vnpAmount != order.getAmount()) {
            log.warn("VNPay IPN: Số tiền không khớp (VNPay: {}, DB: {})", vnpAmount, order.getAmount());
            return new VNPayIpnResponse("04", "Invalid Amount");
        }

        // Bước 5: Kiểm tra trạng thái đơn hàng (chỉ xử lý nếu PENDING)
        if (order.getStatus() != PaymentStatus.PENDING) {
            log.info("VNPay IPN: Đơn hàng {} đã được xử lý trước đó với trạng thái {}", orderCode, order.getStatus());
            return new VNPayIpnResponse("02", "Order already confirmed");
        }

        // Bước 6: Cập nhật thông tin phản hồi từ gateway
        order.setGatewayTransactionNo(vnpTransactionNo);
        order.setBankCode(vnpBankCode);
        order.setResponseCode(vnpResponseCode);

        if ("00".equals(vnpResponseCode) && "00".equals(vnpTransactionStatus)) {
            order.setStatus(PaymentStatus.SUCCESS);
            order.setPaidAt(Instant.now());

            // Cộng Crystal cho user
            crystalService.addCrystal(
                    order.getUser(),
                    order.getCrystalAmount(),
                    CrystalTransactionType.TOPUP_VNPAY,
                    order.getOrderCode(),
                    "Nap goi " + order.getCrystalPackage().getName()
            );
            log.info("VNPay IPN: Đơn hàng {} thanh toán thành công, đã cộng {} Crystal cho user {}",
                    orderCode, order.getCrystalAmount(), order.getUser().getId());
        } else {
            order.setStatus(PaymentStatus.FAILED);
            log.warn("VNPay IPN: Đơn hàng {} thất bại với responseCode: {}, transactionStatus: {}",
                    orderCode, vnpResponseCode, vnpTransactionStatus);
        }

        paymentOrderRepo.save(order);
        return new VNPayIpnResponse("00", "Confirm Success");
    }

    /**
     * Build URL điều hướng Frontend khi khách hàng hoàn tất thanh toán trên VNPay
     */
    public String buildFrontendReturnRedirectUrl(Map<String, String> params) {
        boolean isValid = paymentGateway.verifySignature(params);
        String orderCode = params.get("vnp_TxnRef");
        String responseCode = params.get("vnp_ResponseCode");

        String baseUrl = vnPayProperties.getFrontendReturnUrl();
        if (baseUrl == null || baseUrl.isEmpty()) {
            baseUrl = "http://localhost:5173/payment-result";
        }

        if (isValid && "00".equals(responseCode)) {
            return baseUrl + "?status=success&orderCode=" + (orderCode != null ? orderCode : "");
        } else {
            return baseUrl + "?status=failed&orderCode=" + (orderCode != null ? orderCode : "");
        }
    }
}
