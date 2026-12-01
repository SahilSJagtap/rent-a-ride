package com.rentaride.controller;

import com.rentaride.dto.BookingDtos.BookingResponse;
import com.rentaride.dto.BookingDtos.CreateBookingRequest;
import com.rentaride.dto.PageResponse;
import com.rentaride.dto.PaymentDtos.PaymentRequest;
import com.rentaride.dto.PaymentDtos.PaymentResponse;
import com.rentaride.dto.ReviewDtos.ReviewRequest;
import com.rentaride.dto.ReviewDtos.ReviewResponse;
import com.rentaride.service.BookingService;
import com.rentaride.service.PaymentService;
import com.rentaride.service.ReviewService;
import com.rentaride.util.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** All endpoints require ROLE_CUSTOMER (enforced in SecurityConfig) and act only on the caller's own data. */
@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final ReviewService reviewService;

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse createBooking(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.create(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/bookings")
    public PageResponse<BookingResponse> myBookings(@RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return bookingService.listMine(SecurityUtils.currentUserId(), page, size);
    }

    @GetMapping("/bookings/{id}")
    public BookingResponse myBooking(@PathVariable Long id) {
        return bookingService.getMine(SecurityUtils.currentUserId(), id);
    }

    @PostMapping("/bookings/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id) {
        return bookingService.cancel(SecurityUtils.currentUserId(), id);
    }

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse pay(@Valid @RequestBody PaymentRequest request) {
        return paymentService.pay(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/bookings/{id}/payments")
    public List<PaymentResponse> bookingPayments(@PathVariable Long id) {
        return paymentService.listForBooking(SecurityUtils.currentUserId(), id);
    }

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse review(@Valid @RequestBody ReviewRequest request) {
        return reviewService.create(SecurityUtils.currentUserId(), request);
    }
}
