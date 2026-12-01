package com.rentaride.service;

import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.BookingFinancialRepository;
import com.rentaride.util.FinanceMath;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Records the commission split for a successful payment.
 * Called from PaymentService inside the SAME transaction as the payment, so payment, booking status and
 * financial record commit or roll back together. The caller never supplies amounts; everything is derived
 * from the persisted booking/payment and the active commission configuration.
 */
@Service
@RequiredArgsConstructor
public class FinancialRecordingService {

    private final BookingFinancialRepository bookingFinancialRepository;
    private final CommissionService commissionService;
    private final FinancialAuditService audit;

    @Transactional
    public BookingFinancial recordSuccessfulPayment(Payment payment) {
        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Only SUCCESS payments generate commission records");
        }
        Booking booking = payment.getBooking();

        // Idempotency: one financial record per booking (also enforced by unique constraints).
        Optional<BookingFinancial> existing = bookingFinancialRepository.findByBookingId(booking.getId());
        if (existing.isPresent()) {
            BookingFinancial bf = existing.get();
            if (bf.getPayment().getId().equals(payment.getId())) {
                return bf;
            }
            throw ApiException.conflict("A successful payment is already recorded for this booking");
        }

        if (payment.getAmount().compareTo(booking.getTotalAmount()) != 0) {
            throw new IllegalStateException("Payment amount does not match the booking total");
        }

        CommissionConfig config = commissionService.getOrCreateActive();
        BigDecimal gross = payment.getAmount().setScale(FinanceMath.SCALE, FinanceMath.ROUNDING);
        BigDecimal commission = FinanceMath.commission(gross, config.getRatePercent());
        BigDecimal vendorEarning = FinanceMath.vendorEarning(gross, commission);

        BookingFinancial bf = new BookingFinancial();
        bf.setBooking(booking);
        bf.setPayment(payment);
        bf.setVendor(booking.getVehicle().getVendor());
        bf.setGrossAmount(gross);
        bf.setCommissionPercent(config.getRatePercent());   // snapshot
        bf.setCommissionAmount(commission);
        bf.setVendorEarning(vendorEarning);
        bf.setStatus(FinancialStatus.RECORDED);
        BookingFinancial saved = bookingFinancialRepository.save(bf);

        audit.log(AuditAction.FINANCIAL_RECORDED, null, "BOOKING_FINANCIAL", saved.getId(),
                "booking=" + booking.getBookingReference() + " gross=" + gross + " rate=" + config.getRatePercent()
                        + "% commission=" + commission + " vendorEarning=" + vendorEarning);
        return saved;
    }
}
