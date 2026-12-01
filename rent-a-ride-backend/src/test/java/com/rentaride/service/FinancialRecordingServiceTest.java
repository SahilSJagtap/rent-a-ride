package com.rentaride.service;

import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.BookingFinancialRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FinancialRecordingServiceTest {

    @Mock BookingFinancialRepository repository;
    @Mock CommissionService commissionService;
    @Mock FinancialAuditService audit;
    @InjectMocks FinancialRecordingService service;

    private Vendor vendor;
    private CommissionConfig config;

    @BeforeEach
    void setUp() {
        vendor = new Vendor();
        vendor.setId(1L);
        config = new CommissionConfig();
        config.setRatePercent(new BigDecimal("10.00"));
        when(commissionService.getOrCreateActive()).thenAnswer(inv -> config);
        when(repository.findByBookingId(any())).thenReturn(Optional.empty());
        when(repository.save(any(BookingFinancial.class))).thenAnswer(inv -> {
            BookingFinancial bf = inv.getArgument(0);
            bf.setId(77L);
            return bf;
        });
    }

    private Payment payment(long bookingId, long paymentId, PaymentStatus status, String amount) {
        Vehicle vehicle = new Vehicle();
        vehicle.setVendor(vendor);
        Booking booking = new Booking();
        booking.setId(bookingId);
        booking.setBookingReference("BKG-" + bookingId);
        booking.setVehicle(vehicle);
        booking.setTotalAmount(new BigDecimal(amount));
        Payment p = new Payment();
        p.setId(paymentId);
        p.setBooking(booking);
        p.setAmount(new BigDecimal(amount));
        p.setStatus(status);
        return p;
    }

    @Test
    void successfulPayment_of1000At10Percent_gives100Commission_and900VendorEarning() {
        BookingFinancial bf = service.recordSuccessfulPayment(payment(1, 1, PaymentStatus.SUCCESS, "1000.00"));
        assertEquals(new BigDecimal("1000.00"), bf.getGrossAmount());
        assertEquals(new BigDecimal("10.00"), bf.getCommissionPercent());
        assertEquals(new BigDecimal("100.00"), bf.getCommissionAmount());
        assertEquals(new BigDecimal("900.00"), bf.getVendorEarning());
        assertEquals(FinancialStatus.RECORDED, bf.getStatus());
        verify(repository).save(any(BookingFinancial.class));
    }

    @Test
    void failedPayment_createsNoFinancialRecord() {
        assertThrows(IllegalStateException.class,
                () -> service.recordSuccessfulPayment(payment(1, 1, PaymentStatus.FAILED, "1000.00")));
        verify(repository, never()).save(any(BookingFinancial.class));
    }

    @Test
    void pendingPayment_createsNoFinancialRecord() {
        assertThrows(IllegalStateException.class,
                () -> service.recordSuccessfulPayment(payment(1, 1, PaymentStatus.PENDING, "1000.00")));
        verify(repository, never()).save(any(BookingFinancial.class));
    }

    @Test
    void duplicateSuccessProcessing_isIdempotent() {
        Payment p = payment(1, 1, PaymentStatus.SUCCESS, "1000.00");
        BookingFinancial existing = new BookingFinancial();
        existing.setId(5L);
        existing.setPayment(p);
        when(repository.findByBookingId(1L)).thenReturn(Optional.of(existing));

        BookingFinancial result = service.recordSuccessfulPayment(p);

        assertSame(existing, result);
        verify(repository, never()).save(any(BookingFinancial.class));
    }

    @Test
    void secondDifferentPaymentForSameBooking_isRejected() {
        Payment first = payment(1, 1, PaymentStatus.SUCCESS, "1000.00");
        BookingFinancial existing = new BookingFinancial();
        existing.setPayment(first);
        when(repository.findByBookingId(1L)).thenReturn(Optional.of(existing));

        assertThrows(ApiException.class,
                () -> service.recordSuccessfulPayment(payment(1, 2, PaymentStatus.SUCCESS, "1000.00")));
        verify(repository, never()).save(any(BookingFinancial.class));
    }

    @Test
    void changingTheRate_doesNotAlterExistingSnapshots() {
        BookingFinancial before = service.recordSuccessfulPayment(payment(1, 1, PaymentStatus.SUCCESS, "1000.00"));

        config = new CommissionConfig();                       // admin changes the rate to 20%
        config.setRatePercent(new BigDecimal("20.00"));
        BookingFinancial after = service.recordSuccessfulPayment(payment(2, 2, PaymentStatus.SUCCESS, "1000.00"));

        assertEquals(new BigDecimal("10.00"), before.getCommissionPercent());
        assertEquals(new BigDecimal("100.00"), before.getCommissionAmount());
        assertEquals(new BigDecimal("20.00"), after.getCommissionPercent());
        assertEquals(new BigDecimal("200.00"), after.getCommissionAmount());
    }

    @Test
    void paymentAmountNotMatchingBooking_isRejected() {
        Payment p = payment(1, 1, PaymentStatus.SUCCESS, "1000.00");
        p.setAmount(new BigDecimal("999.00"));
        assertThrows(IllegalStateException.class, () -> service.recordSuccessfulPayment(p));
        verify(repository, never()).save(any(BookingFinancial.class));
    }
}
