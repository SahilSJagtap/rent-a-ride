package com.rentaride.service;

import com.rentaride.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class BookingPolicyTest {

	private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

	private BookingPolicy policyAt(String isoDateTime) {
		Clock clock = Clock.fixed(LocalDateTime.parse(isoDateTime).atZone(ZONE).toInstant(), ZONE);
		return new BookingPolicy(clock, 15);
	}

	@Test
	void oct20ToOct23_isThreeBillableDays_andTotalIs1500() {
		BookingPolicy policy = policyAt("2026-10-01T09:00:00");
		int days = policy.billableDays(LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 23));
		assertEquals(3, days);
		assertEquals(0, new BigDecimal("1500.00").compareTo(policy.totalAmount(new BigDecimal("500.00"), days)));
	}

	@Test
	void returnDateMustBeAfterPickupDate() {
		BookingPolicy policy = policyAt("2026-10-01T09:00:00");
		LocalDate d = LocalDate.of(2026, 10, 20);
		assertThrows(ApiException.class, () -> policy.billableDays(d, d));
		assertThrows(ApiException.class, () -> policy.billableDays(d, d.minusDays(1)));
	}

	@Test
	void pickupIsAlwaysTenAm() {
		BookingPolicy policy = policyAt("2026-10-01T09:00:00");
		assertEquals(LocalDateTime.of(2026, 10, 20, 10, 0), policy.pickupAt(LocalDate.of(2026, 10, 20)));
	}

	@Test
	void cancellationAllowedUpToExactly24HoursBeforePickup() {
		LocalDateTime pickup = LocalDateTime.of(2026, 10, 20, 10, 0);
		assertTrue(policyAt("2026-10-19T10:00:00").canCancel(pickup));    // exactly 24h before
		assertFalse(policyAt("2026-10-19T10:00:01").canCancel(pickup));   // one second late
		assertTrue(policyAt("2026-10-10T08:00:00").canCancel(pickup));
	}

	@Test
	void unpaidBookingExpiresAfterPaymentWindow() {
		BookingPolicy policy = policyAt("2026-10-01T12:00:00");
		assertTrue(policy.isPaymentWindowOpen(LocalDateTime.of(2026, 10, 1, 11, 50)));   // 10 min old
		assertFalse(policy.isPaymentWindowOpen(LocalDateTime.of(2026, 10, 1, 11, 40)));  // 20 min old
	}
}
