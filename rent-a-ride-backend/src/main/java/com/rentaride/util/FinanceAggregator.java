package com.rentaride.util;

import com.rentaride.entity.BookingStatus;
import com.rentaride.entity.FinancialStatus;

import java.math.BigDecimal;
import java.util.List;

/**
 * Pure aggregation rules (no database) so reconciliation can be unit tested.
 *
 * Buckets for RECORDED (not refunded) financials, by booking status:
 *   COMPLETED -> eligible for payout; CANCELLED -> held (awaiting refund decision); anything else -> pending.
 * REFUNDED financials are excluded from commission/earnings and shown only as refundedGross.
 *
 * Balance = eligible + adjustments - paid - reserved.  Outstanding payable = max(0, balance).
 * FAILED payouts are never subtracted, which is exactly how a failed payout "releases" its reservation.
 */
public final class FinanceAggregator {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(FinanceMath.SCALE);

    private FinanceAggregator() {
    }

    public record Row(FinancialStatus financialStatus, BookingStatus bookingStatus,
                      BigDecimal gross, BigDecimal commission, BigDecimal earning) {
    }

    public record Totals(BigDecimal grossAll, BigDecimal refundedGross, BigDecimal commission,
                         BigDecimal earnings, BigDecimal pending, BigDecimal held, BigDecimal eligible) {
    }

    public static Totals totals(List<Row> rows) {
        BigDecimal grossAll = ZERO;
        BigDecimal refunded = ZERO;
        BigDecimal commission = ZERO;
        BigDecimal earnings = ZERO;
        BigDecimal pending = ZERO;
        BigDecimal held = ZERO;
        BigDecimal eligible = ZERO;

        for (Row r : rows) {
            grossAll = grossAll.add(r.gross());
            if (r.financialStatus() == FinancialStatus.REFUNDED) {
                refunded = refunded.add(r.gross());
                continue;
            }
            commission = commission.add(r.commission());
            earnings = earnings.add(r.earning());
            switch (r.bookingStatus()) {
                case COMPLETED -> eligible = eligible.add(r.earning());
                case CANCELLED -> held = held.add(r.earning());
                default -> pending = pending.add(r.earning());
            }
        }
        return new Totals(grossAll, refunded, commission, earnings, pending, held, eligible);
    }

    public static BigDecimal balance(BigDecimal eligible, BigDecimal adjustments, BigDecimal paid, BigDecimal reserved) {
        return eligible.add(adjustments).subtract(paid).subtract(reserved);
    }

    public static BigDecimal outstanding(BigDecimal eligible, BigDecimal adjustments, BigDecimal paid, BigDecimal reserved) {
        BigDecimal balance = balance(eligible, adjustments, paid, reserved);
        return balance.signum() < 0 ? ZERO : balance;
    }

    public static BigDecimal nz(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    public static BigDecimal zero() {
        return ZERO;
    }
}
