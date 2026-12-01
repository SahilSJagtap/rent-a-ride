package com.rentaride.service;

import com.rentaride.dto.FinanceDtos.AdjustmentRequest;
import com.rentaride.dto.FinanceDtos.AdjustmentResponse;
import com.rentaride.dto.FinanceDtos.BookingFinancialResponse;
import com.rentaride.dto.PageResponse;
import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.*;
import com.rentaride.util.FinanceMath;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Explicit refunds and adjustments. Historical amounts are never edited:
 *  - refund of a CANCELLED booking flips booking_financials.status to REFUNDED (amounts untouched);
 *  - any other correction is a new signed row in vendor_adjustments.
 */
@Service
@RequiredArgsConstructor
public class FinancialAdjustmentService {

    private final BookingRepository bookingRepository;
    private final BookingFinancialRepository bookingFinancialRepository;
    private final VendorRepository vendorRepository;
    private final VendorAdjustmentRepository adjustmentRepository;
    private final UserRepository userRepository;
    private final FinancialAuditService audit;
    private final BookingPolicy policy;

    /** Records that the customer was refunded for a cancelled booking (simulated; no money moves here). */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingFinancialResponse recordRefund(Long adminId, Long bookingId, String reason) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        BookingFinancial bf = bookingFinancialRepository.findByBookingId(bookingId)
                .orElseThrow(() -> ApiException.notFound("No successful payment is recorded for this booking"));

        if (bf.getStatus() == FinancialStatus.REFUNDED) {
            throw ApiException.conflict("This booking has already been refunded");
        }
        if (booking.getStatus() != BookingStatus.CANCELLED) {
            throw ApiException.conflict("Only CANCELLED bookings can be refunded here (current: " + booking.getStatus()
                    + "). For a completed booking record a negative adjustment instead");
        }
        bf.setStatus(FinancialStatus.REFUNDED);
        bf.setRefundedAt(policy.now());
        audit.log(AuditAction.REFUND_RECORDED, adminId, "BOOKING_FINANCIAL", bf.getId(),
                "booking=" + booking.getBookingReference() + " gross=" + bf.getGrossAmount() + " reason=" + reason.trim());
        return BookingFinancialResponse.from(bf);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdjustmentResponse createAdjustment(Long adminId, Long vendorId, AdjustmentRequest req) {
        Vendor vendor = vendorRepository.findByIdForUpdate(vendorId)          // same lock as payouts
                .orElseThrow(() -> ApiException.notFound("Vendor not found"));
        BigDecimal amount = req.amount().setScale(FinanceMath.SCALE, FinanceMath.ROUNDING);
        if (amount.signum() == 0) {
            throw ApiException.badRequest("Adjustment amount must not be zero");
        }
        Booking booking = null;
        if (req.bookingId() != null) {
            booking = bookingRepository.findById(req.bookingId())
                    .orElseThrow(() -> ApiException.notFound("Booking not found"));
            if (!booking.getVehicle().getVendor().getId().equals(vendor.getId())) {
                throw ApiException.badRequest("Booking does not belong to this vendor");
            }
        }
        VendorAdjustment adjustment = new VendorAdjustment();
        adjustment.setVendor(vendor);
        adjustment.setBooking(booking);
        adjustment.setAmount(amount);
        adjustment.setAdjustmentType(req.type());
        adjustment.setReason(req.reason().trim());
        adjustment.setCreatedBy(userRepository.getReferenceById(adminId));
        VendorAdjustment saved = adjustmentRepository.save(adjustment);

        audit.log(AuditAction.ADJUSTMENT_CREATED, adminId, "VENDOR_ADJUSTMENT", saved.getId(),
                "vendor=" + vendorId + " amount=" + amount + " type=" + req.type() + " reason=" + saved.getReason());
        return AdjustmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<AdjustmentResponse> list(Long vendorId, int page, int size) {
        if (!vendorRepository.existsById(vendorId)) {
            throw ApiException.notFound("Vendor not found");
        }
        return PageResponse.of(adjustmentRepository.findByVendorId(vendorId, Paging.of(page, size))
                .map(AdjustmentResponse::from));
    }
}
