package com.rentaride.service;

import com.rentaride.dto.FinanceDtos.PayoutResponse;
import com.rentaride.dto.FinanceDtos.VendorFinanceSummary;
import com.rentaride.dto.FinanceDtos.VendorPayoutResponse;
import com.rentaride.dto.PageResponse;
import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.UserRepository;
import com.rentaride.repository.VendorPayoutRepository;
import com.rentaride.repository.VendorRepository;
import com.rentaride.util.FinanceMath;
import com.rentaride.util.Paging;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Payout workflow (SIMULATED / manually confirmed; no real bank transfer happens here):
 *   initiate -> INITIATED (amount reserved)  --complete--> PAID
 *                                            --fail----->  FAILED (reservation released) --retry--> INITIATED
 *
 * Concurrency: every operation that can change a vendor's available balance first takes a
 * SELECT ... FOR UPDATE lock (vendor row, or payout row then vendor row for retry) BEFORE any plain read, and runs
 * at READ COMMITTED so the balance is always computed from the latest committed data.
 */
@Service
@RequiredArgsConstructor
public class PayoutService {

    private final VendorPayoutRepository payoutRepository;
    private final VendorRepository vendorRepository;
    private final UserRepository userRepository;
    private final FinanceReportingService reporting;
    private final FinancialAuditService audit;
    private final BookingPolicy policy;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PayoutResponse initiate(Long adminId, Long vendorId, BigDecimal amount, String idempotencyKey) {
        Vendor vendor = vendorRepository.findByIdForUpdate(vendorId)          // lock first
                .orElseThrow(() -> ApiException.notFound("Vendor not found"));

        String key = normalizeKey(idempotencyKey);
        if (key != null) {
            Optional<VendorPayout> existing = payoutRepository.findByIdempotencyKey(key);
            if (existing.isPresent()) {
                VendorPayout p = existing.get();
                if (p.getVendor().getId().equals(vendorId) && p.getAmount().compareTo(amount) == 0) {
                    return PayoutResponse.from(p);   // safe replay of the same request
                }
                throw ApiException.conflict("Idempotency-Key was already used for a different request");
            }
        }

        if (amount == null || amount.signum() <= 0) {
            throw ApiException.badRequest("Payout amount must be greater than 0");
        }
        BigDecimal payoutAmount = amount.setScale(FinanceMath.SCALE, FinanceMath.ROUNDING);
        ensureVendorCanBePaid(vendor);

        VendorFinanceSummary summary = reporting.summaryFor(vendor);
        if (payoutAmount.compareTo(summary.outstandingPayable()) > 0) {
            throw ApiException.badRequest("Amount exceeds the eligible unpaid balance of " + summary.outstandingPayable());
        }

        VendorPayout payout = new VendorPayout();
        payout.setPayoutReference("PO-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        payout.setVendor(vendor);
        payout.setAmount(payoutAmount);
        payout.setStatus(PayoutStatus.INITIATED);
        payout.setIdempotencyKey(key);
        payout.setInitiatedBy(userRepository.getReferenceById(adminId));
        payout.setInitiatedAt(policy.now());
        payout.setAttemptCount(1);
        VendorPayout saved = payoutRepository.save(payout);

        audit.log(AuditAction.PAYOUT_INITIATED, adminId, "VENDOR_PAYOUT", saved.getId(),
                "vendor=" + vendorId + " amount=" + payoutAmount + " ref=" + saved.getPayoutReference());
        return PayoutResponse.from(saved);
    }

    /** Admin confirms the (simulated or manual) transfer succeeded. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PayoutResponse complete(Long adminId, Long payoutId, String transferReference) {
        VendorPayout payout = payoutRepository.findByIdForUpdate(payoutId)
                .orElseThrow(() -> ApiException.notFound("Payout not found"));
        if (payout.getStatus() != PayoutStatus.INITIATED) {
            throw ApiException.conflict("Only INITIATED payouts can be completed (current: " + payout.getStatus() + ")");
        }
        payout.setStatus(PayoutStatus.PAID);
        payout.setCompletedAt(policy.now());
        payout.setFailureReason(null);
        if (transferReference != null && !transferReference.isBlank()) {
            payout.setTransferReference(transferReference.trim());
        }
        audit.log(AuditAction.PAYOUT_PAID, adminId, "VENDOR_PAYOUT", payout.getId(),
                "amount=" + payout.getAmount() + " transferReference=" + payout.getTransferReference());
        return PayoutResponse.from(payout);
    }

    /** The reservation is released simply because FAILED payouts are not counted as paid or reserved. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PayoutResponse fail(Long adminId, Long payoutId, String reason) {
        VendorPayout payout = payoutRepository.findByIdForUpdate(payoutId)
                .orElseThrow(() -> ApiException.notFound("Payout not found"));
        if (payout.getStatus() != PayoutStatus.INITIATED) {
            throw ApiException.conflict("Only INITIATED payouts can be marked as failed (current: " + payout.getStatus() + ")");
        }
        payout.setStatus(PayoutStatus.FAILED);
        payout.setFailureReason(reason.trim());
        audit.log(AuditAction.PAYOUT_FAILED, adminId, "VENDOR_PAYOUT", payout.getId(),
                "amount=" + payout.getAmount() + " reason=" + reason.trim());
        return PayoutResponse.from(payout);
    }

    /** Re-reserves a FAILED payout if the vendor still has enough available balance. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PayoutResponse retry(Long adminId, Long payoutId) {
        VendorPayout payout = payoutRepository.findByIdForUpdate(payoutId)     // lock order: payout, then vendor
                .orElseThrow(() -> ApiException.notFound("Payout not found"));
        Vendor vendor = vendorRepository.findByIdForUpdate(payout.getVendor().getId())
                .orElseThrow(() -> ApiException.notFound("Vendor not found"));

        if (payout.getStatus() != PayoutStatus.FAILED) {
            throw ApiException.conflict("Only FAILED payouts can be retried (current: " + payout.getStatus() + ")");
        }
        ensureVendorCanBePaid(vendor);

        // The FAILED payout is not part of paid/reserved, so outstanding already includes its amount again.
        VendorFinanceSummary summary = reporting.summaryFor(vendor);
        if (payout.getAmount().compareTo(summary.outstandingPayable()) > 0) {
            throw ApiException.conflict("Available balance (" + summary.outstandingPayable()
                    + ") is lower than the payout amount (" + payout.getAmount() + ")");
        }
        payout.setStatus(PayoutStatus.INITIATED);
        payout.setAttemptCount(payout.getAttemptCount() + 1);
        payout.setFailureReason(null);
        audit.log(AuditAction.PAYOUT_RETRIED, adminId, "VENDOR_PAYOUT", payout.getId(),
                "attempt=" + payout.getAttemptCount() + " amount=" + payout.getAmount());
        return PayoutResponse.from(payout);
    }

    // ---------------- queries ----------------

    @Transactional(readOnly = true)
    public PageResponse<PayoutResponse> list(Long vendorId, PayoutStatus status, int page, int size) {
        Specification<VendorPayout> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (vendorId != null) {
                predicates.add(cb.equal(root.get("vendor").get("id"), vendorId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.of(payoutRepository.findAll(spec, Paging.of(page, size)).map(PayoutResponse::from));
    }

    @Transactional(readOnly = true)
    public PayoutResponse get(Long payoutId) {
        return PayoutResponse.from(payoutRepository.findById(payoutId)
                .orElseThrow(() -> ApiException.notFound("Payout not found")));
    }

    @Transactional(readOnly = true)
    public PageResponse<VendorPayoutResponse> listForVendorUser(Long userId, int page, int size) {
        Vendor vendor = requireVendorByUser(userId);
        return PageResponse.of(payoutRepository.findByVendorId(vendor.getId(), Paging.of(page, size))
                .map(VendorPayoutResponse::from));
    }

    @Transactional(readOnly = true)
    public VendorPayoutResponse getForVendorUser(Long userId, Long payoutId) {
        Vendor vendor = requireVendorByUser(userId);
        VendorPayout payout = payoutRepository.findById(payoutId)
                .orElseThrow(() -> ApiException.notFound("Payout not found"));
        if (!payout.getVendor().getId().equals(vendor.getId())) {
            throw ApiException.notFound("Payout not found");   // never reveal other vendors' payouts
        }
        return VendorPayoutResponse.from(payout);
    }

    // ---------------- helpers ----------------

    private void ensureVendorCanBePaid(Vendor vendor) {
        if (vendor.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw ApiException.conflict("Vendor is not approved for payouts");
        }
        if (vendor.getUser().getStatus() != UserStatus.ACTIVE) {
            throw ApiException.conflict("Vendor account is not active");
        }
    }

    private Vendor requireVendorByUser(Long userId) {
        return vendorRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No vendor profile for this account"));
    }

    private static String normalizeKey(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String trimmed = key.trim();
        if (trimmed.length() > 100) {
            throw ApiException.badRequest("Idempotency-Key must be at most 100 characters");
        }
        return trimmed;
    }
}
