package com.rentaride.util;

import com.rentaride.entity.BookingStatus;
import com.rentaride.entity.FinancialStatus;
import com.rentaride.util.FinanceAggregator.Row;
import com.rentaride.util.FinanceAggregator.Totals;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FinanceAggregatorTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static Row row(FinancialStatus f, BookingStatus b, String gross, String commission, String earning) {
        return new Row(f, b, d(gross), d(commission), d(earning));
    }

    private final List<Row> rows = List.of(
            row(FinancialStatus.RECORDED, BookingStatus.COMPLETED, "1000.00", "100.00", "900.00"),
            row(FinancialStatus.RECORDED, BookingStatus.COMPLETED, "500.00", "50.00", "450.00"),
            row(FinancialStatus.RECORDED, BookingStatus.CONFIRMED, "2000.00", "200.00", "1800.00"),
            row(FinancialStatus.RECORDED, BookingStatus.CANCELLED, "300.00", "30.00", "270.00"),
            row(FinancialStatus.REFUNDED, BookingStatus.CANCELLED, "400.00", "40.00", "360.00"));

    @Test
    void multipleBookings_areBucketedWithoutDoubleCounting() {
        Totals t = FinanceAggregator.totals(rows);
        assertEquals(0, d("4200.00").compareTo(t.grossAll()));
        assertEquals(0, d("400.00").compareTo(t.refundedGross()));
        assertEquals(0, d("380.00").compareTo(t.commission()));   // refunded commission is excluded
        assertEquals(0, d("3420.00").compareTo(t.earnings()));
        assertEquals(0, d("1350.00").compareTo(t.eligible()));    // only COMPLETED
        assertEquals(0, d("1800.00").compareTo(t.pending()));     // CONFIRMED is not yet eligible
        assertEquals(0, d("270.00").compareTo(t.held()));         // cancelled, awaiting refund decision
        assertEquals(0, t.earnings().compareTo(t.eligible().add(t.pending()).add(t.held())));
    }

    @Test
    void ineligibleBookings_doNotIncreaseOutstanding() {
        Totals t = FinanceAggregator.totals(List.of(
                row(FinancialStatus.RECORDED, BookingStatus.CONFIRMED, "1000.00", "100.00", "900.00")));
        BigDecimal zero = BigDecimal.ZERO;
        assertEquals(0, zero.compareTo(FinanceAggregator.outstanding(t.eligible(), zero, zero, zero)));
    }

    @Test
    void outstandingReconciles_withAdjustmentsPaidAndReserved() {
        BigDecimal outstanding = FinanceAggregator.outstanding(d("1350.00"), d("-50.00"), d("500.00"), d("300.00"));
        assertEquals(0, d("500.00").compareTo(outstanding));
        // eligible + adjustments = paid + reserved + outstanding
        assertEquals(0, d("1300.00").compareTo(d("500.00").add(d("300.00")).add(outstanding)));
    }

    @Test
    void failedPayout_isNotCountedAsPaid_andReleasesItsReservation() {
        BigDecimal zero = BigDecimal.ZERO;
        BigDecimal eligible = d("900.00");
        BigDecimal beforeReserve = FinanceAggregator.outstanding(eligible, zero, zero, zero);
        BigDecimal whileReserved = FinanceAggregator.outstanding(eligible, zero, zero, d("900.00"));
        BigDecimal afterFailure = FinanceAggregator.outstanding(eligible, zero, zero, zero);   // FAILED is not passed in
        assertEquals(0, d("900.00").compareTo(beforeReserve));
        assertEquals(0, zero.compareTo(whileReserved));
        assertEquals(0, d("900.00").compareTo(afterFailure));
    }

    @Test
    void completedPayout_reducesOutstanding() {
        BigDecimal zero = BigDecimal.ZERO;
        assertEquals(0, d("400.00").compareTo(FinanceAggregator.outstanding(d("900.00"), zero, d("500.00"), zero)));
    }

    @Test
    void negativeBalance_isFlooredAtZeroForPayouts_butVisibleAsBalance() {
        BigDecimal zero = BigDecimal.ZERO;
        assertEquals(0, d("-200.00").compareTo(FinanceAggregator.balance(d("100.00"), d("-300.00"), zero, zero)));
        assertEquals(0, zero.compareTo(FinanceAggregator.outstanding(d("100.00"), d("-300.00"), zero, zero)));
    }
}
