package com.rentaride.service;

import com.rentaride.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/** Pure business rules for dates and pricing. No database access, so it is trivial to unit test. */
@Component
public class BookingPolicy {

    public static final LocalTime PICKUP_TIME = LocalTime.of(10, 0);
    public static final long CANCELLATION_CUTOFF_HOURS = 24;

    private final Clock clock;
    private final long paymentWindowMinutes;

    public BookingPolicy(Clock clock,
                         @Value("${rentaride.booking.payment-window-minutes}") long paymentWindowMinutes) {
        this.clock = clock;
        this.paymentWindowMinutes = paymentWindowMinutes;
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public LocalDateTime pickupAt(LocalDate pickupDate) {
        return pickupDate.atTime(PICKUP_TIME);
    }

    /** Billable days = return date - pickup date. The return date itself is not charged. */
    public int billableDays(LocalDate pickupDate, LocalDate returnDate) {
        if (!returnDate.isAfter(pickupDate)) {
            throw ApiException.badRequest("Return date must be later than the pickup date (minimum 1 billable day)");
        }
        return (int) ChronoUnit.DAYS.between(pickupDate, returnDate);
    }

    public BigDecimal totalAmount(BigDecimal dailyRateSnapshot, int billableDays) {
        return dailyRateSnapshot.multiply(BigDecimal.valueOf(billableDays)).setScale(2);
    }

    /** Cancellation is allowed until exactly 24 hours before the scheduled pickup (inclusive). */
    public boolean canCancel(LocalDateTime pickupAt) {
        return !now().isAfter(pickupAt.minusHours(CANCELLATION_CUTOFF_HOURS));
    }

    /** An unpaid booking created before this instant has run out of payment time. */
    public LocalDateTime pendingCutoff() {
        return now().minusMinutes(paymentWindowMinutes);
    }

    public boolean isPaymentWindowOpen(LocalDateTime bookingCreatedAt) {
        return bookingCreatedAt.isAfter(pendingCutoff());
    }
}
