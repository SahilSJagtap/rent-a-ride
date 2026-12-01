package com.rentaride.service;

import com.rentaride.dto.FinanceDtos.PayoutResponse;
import com.rentaride.dto.FinanceDtos.VendorFinanceSummary;
import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.UserRepository;
import com.rentaride.repository.VendorPayoutRepository;
import com.rentaride.repository.VendorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PayoutServiceTest {

    @Mock VendorPayoutRepository payoutRepository;
    @Mock VendorRepository vendorRepository;
    @Mock UserRepository userRepository;
    @Mock FinanceReportingService reporting;
    @Mock FinancialAuditService audit;
    @Mock BookingPolicy policy;
    @InjectMocks PayoutService service;

    private Vendor vendor;
    private User admin;

    @BeforeEach
    void setUp() {
        User vendorUser = new User();
        vendorUser.setId(5L);
        vendorUser.setStatus(UserStatus.ACTIVE);
        vendor = new Vendor();
        vendor.setId(1L);
        vendor.setUser(vendorUser);
        vendor.setBusinessName("Ravi Rentals");
        vendor.setApprovalStatus(ApprovalStatus.APPROVED);
        admin = new User();
        admin.setId(9L);
        admin.setFullName("Admin");

        when(vendorRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(vendor));
        when(userRepository.getReferenceById(9L)).thenReturn(admin);
        when(policy.now()).thenReturn(LocalDateTime.of(2026, 10, 19, 12, 0));
        when(payoutRepository.save(any(VendorPayout.class))).thenAnswer(inv -> {
            VendorPayout p = inv.getArgument(0);
            p.setId(100L);
            return p;
        });
        outstanding("900.00");
    }

    private void outstanding(String value) {
        BigDecimal z = BigDecimal.ZERO;
        when(reporting.summaryFor(vendor)).thenReturn(new VendorFinanceSummary(1L, "Ravi Rentals",
                z, z, z, z, z, z, z, z, z, z, z, new BigDecimal(value)));
    }

    private VendorPayout payout(PayoutStatus status, String amount) {
        VendorPayout p = new VendorPayout();
        p.setId(100L);
        p.setVendor(vendor);
        p.setAmount(new BigDecimal(amount));
        p.setStatus(status);
        p.setInitiatedBy(admin);
        p.setAttemptCount(1);
        when(payoutRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(p));
        return p;
    }

    @Test
    void adminCanInitiatePayoutWithinEligibleBalance() {
        PayoutResponse r = service.initiate(9L, 1L, new BigDecimal("900.00"), null);
        assertEquals(PayoutStatus.INITIATED, r.status());     // never PAID merely because it was requested
        assertEquals(0, new BigDecimal("900.00").compareTo(r.amount()));
        assertTrue(r.payoutReference().startsWith("PO-"));
        verify(payoutRepository).save(any(VendorPayout.class));
    }

    @Test
    void payoutExceedingEligibleBalance_isRejected() {
        assertThrows(ApiException.class, () -> service.initiate(9L, 1L, new BigDecimal("900.01"), null));
        verify(payoutRepository, never()).save(any(VendorPayout.class));
    }

    @Test
    void zeroAndNegativeAmounts_areRejected() {
        assertThrows(ApiException.class, () -> service.initiate(9L, 1L, BigDecimal.ZERO, null));
        assertThrows(ApiException.class, () -> service.initiate(9L, 1L, new BigDecimal("-5.00"), null));
        verify(payoutRepository, never()).save(any(VendorPayout.class));
    }

    @Test
    void unapprovedVendor_cannotBePaid() {
        vendor.setApprovalStatus(ApprovalStatus.REJECTED);
        assertThrows(ApiException.class, () -> service.initiate(9L, 1L, new BigDecimal("100.00"), null));
        verify(payoutRepository, never()).save(any(VendorPayout.class));
    }

    @Test
    void sameIdempotencyKey_returnsExistingPayout_withoutCreatingAnother() {
        VendorPayout existing = payout(PayoutStatus.INITIATED, "400.00");
        when(payoutRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));

        PayoutResponse r = service.initiate(9L, 1L, new BigDecimal("400.00"), "key-1");

        assertEquals(100L, r.id());
        verify(payoutRepository, never()).save(any(VendorPayout.class));
    }

    @Test
    void idempotencyKeyReusedWithDifferentAmount_isRejected() {
        VendorPayout existing = payout(PayoutStatus.INITIATED, "400.00");
        when(payoutRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));
        assertThrows(ApiException.class, () -> service.initiate(9L, 1L, new BigDecimal("500.00"), "key-1"));
    }

    @Test
    void completingTwice_isRejected() {
        payout(PayoutStatus.INITIATED, "900.00");
        PayoutResponse first = service.complete(9L, 100L, "BANK-REF-1");
        assertEquals(PayoutStatus.PAID, first.status());
        assertNotNull(first.completedAt());
        assertThrows(ApiException.class, () -> service.complete(9L, 100L, "BANK-REF-2"));
    }

    @Test
    void failedPayout_canBeRetried_whenBalanceIsStillAvailable() {
        VendorPayout p = payout(PayoutStatus.INITIATED, "900.00");
        PayoutResponse failed = service.fail(9L, 100L, "Bank rejected transfer");
        assertEquals(PayoutStatus.FAILED, failed.status());
        assertEquals("Bank rejected transfer", failed.failureReason());

        PayoutResponse retried = service.retry(9L, 100L);
        assertEquals(PayoutStatus.INITIATED, retried.status());
        assertEquals(2, retried.attemptCount());
        assertNull(p.getFailureReason());
        assertThrows(ApiException.class, () -> service.retry(9L, 100L));   // already INITIATED again
    }

    @Test
    void retry_isRejected_whenBalanceWasConsumedMeanwhile() {
        payout(PayoutStatus.FAILED, "900.00");
        outstanding("400.00");
        assertThrows(ApiException.class, () -> service.retry(9L, 100L));
    }

    @Test
    void paidPayout_cannotBeMarkedFailed() {
        payout(PayoutStatus.PAID, "900.00");
        assertThrows(ApiException.class, () -> service.fail(9L, 100L, "oops"));
    }
}
