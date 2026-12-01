package com.rentaride.service;

import com.rentaride.dto.PageResponse;
import com.rentaride.dto.PaymentDtos.PaymentRequest;
import com.rentaride.dto.PaymentDtos.PaymentResponse;
import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.BookingRepository;
import com.rentaride.repository.CustomerRepository;
import com.rentaride.repository.PaymentRepository;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final BookingPolicy policy;
    private final FinancialRecordingService financialRecordingService;

    @Value("${rentaride.payment.max-attempts}")
    private int maxAttempts;

    @Value("${rentaride.payment.allow-simulated-failure}")
    private boolean allowSimulatedFailure;

    /**
     * Simulated gateway. The booking row is locked, so two parallel requests cannot both pay it.
     * Success: payment SUCCESS and booking CONFIRMED.
     * Failure: payment FAILED; the booking stays PENDING_PAYMENT (customer may retry) until
     * maxAttempts failures, then it becomes PAYMENT_FAILED and the vehicle is released.
     */
    @Transactional
    public PaymentResponse pay(Long userId, PaymentRequest req) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No customer profile for this account"));
        Booking booking = bookingRepository.findByIdForUpdate(req.bookingId())
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.notFound("Booking not found");
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            throw ApiException.conflict("This booking is already paid");
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("A booking in status " + booking.getStatus() + " cannot be paid");
        }
        if (!policy.isPaymentWindowOpen(booking.getCreatedAt())) {
            throw ApiException.conflict("The payment window for this booking has expired; please book again");
        }

        int attempt = paymentRepository.findMaxAttemptNumber(booking.getId()) + 1;
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        payment.setAmount(booking.getTotalAmount());
        payment.setMethod(req.method());
        payment.setAttemptNumber(attempt);
        payment.setStatus(PaymentStatus.PENDING);
        paymentRepository.save(payment);

        boolean failed = allowSimulatedFailure && Boolean.TRUE.equals(req.simulateFailure());
        if (failed) {
            payment.setStatus(PaymentStatus.FAILED);
            if (attempt >= maxAttempts) {
                booking.setStatus(BookingStatus.PAYMENT_FAILED);
            }
        } else {
            payment.setStatus(PaymentStatus.SUCCESS);
            booking.setStatus(BookingStatus.CONFIRMED);
            // Same transaction: commission split is recorded atomically with the successful payment.
            financialRecordingService.recordSuccessfulPayment(payment);
        }
        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listForBooking(Long userId, Long bookingId) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No customer profile for this account"));
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.notFound("Booking not found");
        }
        return paymentRepository.findByBookingIdOrderByAttemptNumberAsc(bookingId).stream()
                .map(PaymentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> listAll(int page, int size) {
        return PageResponse.of(paymentRepository.findAll(Paging.of(page, size)).map(PaymentResponse::from));
    }
}
