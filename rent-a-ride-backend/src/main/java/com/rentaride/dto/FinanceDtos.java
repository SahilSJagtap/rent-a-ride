package com.rentaride.dto;

import com.rentaride.entity.Booking;
import com.rentaride.entity.BookingStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.rentaride.entity.AuditAction;
import com.rentaride.entity.AdjustmentType;
import com.rentaride.entity.PayoutStatus;

import com.rentaride.entity.FinancialAuditLog;
import com.rentaride.entity.CommissionConfig;
import com.rentaride.entity.BookingFinancial;
import com.rentaride.entity.FinancialStatus;
import com.rentaride.entity.VendorPayout;
import com.rentaride.entity.VendorAdjustment;


public final class FinanceDtos {

    private FinanceDtos() {
    }

    // ---------------- requests ----------------

    public record UpdateCommissionRequest(
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal ratePercent) {
    }

    public record InitiatePayoutRequest(
            @NotNull @DecimalMin(value = "0.01", message = "must be greater than 0")
            @Digits(integer = 10, fraction = 2) BigDecimal amount) {
    }

    public record CompletePayoutRequest(@Size(max = 100) String transferReference) {
    }

    public record FailPayoutRequest(@NotBlank @Size(max = 500) String reason) {
    }

    public record RefundRequest(@NotBlank @Size(max = 500) String reason) {
    }

    /** amount is signed: positive credits the vendor, negative debits the vendor. Zero is rejected. */
    public record AdjustmentRequest(
            @NotNull @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @NotNull AdjustmentType type,
            Long bookingId,
            @NotBlank @Size(max = 500) String reason) {
    }

    // ---------------- responses ----------------

    public record CommissionConfigResponse(Long id, BigDecimal ratePercent, boolean active,
                                           Long createdById, LocalDateTime createdAt) {
        public static CommissionConfigResponse from(CommissionConfig c) {
            return new CommissionConfigResponse(c.getId(), c.getRatePercent(), c.isActive(),
                    c.getCreatedBy() == null ? null : c.getCreatedBy().getId(), c.getCreatedAt());
        }
    }

    public record BookingFinancialResponse(Long id, Long bookingId, String bookingReference, BookingStatus bookingStatus,
                                           Long paymentId, String paymentReference, Long vendorId, String businessName,
                                           BigDecimal grossAmount, BigDecimal commissionPercent,
                                           BigDecimal commissionAmount, BigDecimal vendorEarning,
                                           FinancialStatus status, boolean eligibleForPayout,
                                           LocalDateTime createdAt, LocalDateTime refundedAt) {
        public static BookingFinancialResponse from(BookingFinancial bf) {
            Booking b = bf.getBooking();
            boolean eligible = bf.getStatus() == FinancialStatus.RECORDED && b.getStatus() == BookingStatus.COMPLETED;
            return new BookingFinancialResponse(bf.getId(), b.getId(), b.getBookingReference(), b.getStatus(),
                    bf.getPayment().getId(), bf.getPayment().getPaymentReference(),
                    bf.getVendor().getId(), bf.getVendor().getBusinessName(),
                    bf.getGrossAmount(), bf.getCommissionPercent(), bf.getCommissionAmount(), bf.getVendorEarning(),
                    bf.getStatus(), eligible, bf.getCreatedAt(), bf.getRefundedAt());
        }
    }

    public record VendorFinanceSummary(Long vendorId, String businessName,
                                       BigDecimal grossSuccessfulPayments, BigDecimal refundedGrossAmount,
                                       BigDecimal totalPlatformCommission, BigDecimal netVendorEarnings,
                                       BigDecimal pendingEarnings, BigDecimal heldCancelledEarnings,
                                       BigDecimal eligibleEarnings, BigDecimal adjustmentsTotal,
                                       BigDecimal totalPaidOut, BigDecimal reservedInProgress,
                                       BigDecimal failedPayoutsAmount, BigDecimal outstandingPayable) {
    }

    public record AdminFinanceSummary(BigDecimal currentCommissionPercent,
                                      BigDecimal grossSuccessfulPayments, BigDecimal refundedGrossAmount,
                                      BigDecimal totalPlatformCommission, BigDecimal totalVendorEarnings,
                                      BigDecimal pendingEarnings, BigDecimal heldCancelledEarnings,
                                      BigDecimal eligibleEarnings, BigDecimal adjustmentsTotal,
                                      BigDecimal totalPaidOut, BigDecimal reservedInProgress,
                                      BigDecimal failedPayoutsAmount, BigDecimal totalOutstandingBalance) {
    }

    public record EligibleVendorResponse(Long vendorId, String businessName, String email,
                                         BigDecimal eligibleEarnings, BigDecimal adjustmentsTotal,
                                         BigDecimal paidOrReserved, BigDecimal outstandingPayable) {
    }

    /** Admin view of a payout. The payout is SIMULATED/MANUAL: no real bank transfer is made by this system. */
    public record PayoutResponse(Long id, String payoutReference, Long vendorId, String businessName,
                                 BigDecimal amount, PayoutStatus status, String transferReference,
                                 Long initiatedById, String initiatedByName,
                                 LocalDateTime initiatedAt, LocalDateTime completedAt,
                                 String failureReason, int attemptCount, String mode) {
        public static PayoutResponse from(VendorPayout p) {
            return new PayoutResponse(p.getId(), p.getPayoutReference(), p.getVendor().getId(),
                    p.getVendor().getBusinessName(), p.getAmount(), p.getStatus(), p.getTransferReference(),
                    p.getInitiatedBy().getId(), p.getInitiatedBy().getFullName(),
                    p.getInitiatedAt(), p.getCompletedAt(), p.getFailureReason(), p.getAttemptCount(),
                    "SIMULATED_MANUAL");
        }
    }

    /** Vendor view of a payout: no administrator details. */
    public record VendorPayoutResponse(Long id, String payoutReference, BigDecimal amount, PayoutStatus status,
                                       String transferReference, LocalDateTime initiatedAt,
                                       LocalDateTime completedAt, String failureReason, int attemptCount) {
        public static VendorPayoutResponse from(VendorPayout p) {
            return new VendorPayoutResponse(p.getId(), p.getPayoutReference(), p.getAmount(), p.getStatus(),
                    p.getTransferReference(), p.getInitiatedAt(), p.getCompletedAt(),
                    p.getFailureReason(), p.getAttemptCount());
        }
    }

    public record AdjustmentResponse(Long id, Long vendorId, Long bookingId, BigDecimal amount,
                                     AdjustmentType type, String reason, Long createdById, LocalDateTime createdAt) {
        public static AdjustmentResponse from(VendorAdjustment a) {
            return new AdjustmentResponse(a.getId(), a.getVendor().getId(),
                    a.getBooking() == null ? null : a.getBooking().getId(), a.getAmount(),
                    a.getAdjustmentType(), a.getReason(), a.getCreatedBy().getId(), a.getCreatedAt());
        }
    }

    public record AuditLogResponse(Long id, AuditAction action, Long actorUserId, String entityType,
                                   Long entityId, String details, LocalDateTime createdAt) {
        public static AuditLogResponse from(FinancialAuditLog l) {
            return new AuditLogResponse(l.getId(), l.getAction(), l.getActorUserId(), l.getEntityType(),
                    l.getEntityId(), l.getDetails(), l.getCreatedAt());
        }
    }
}
