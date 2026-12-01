package com.rentaride.dto;

import com.rentaride.entity.BookingStatus;
import com.rentaride.entity.Payment;
import com.rentaride.entity.PaymentMethod;
import com.rentaride.entity.PaymentStatus;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    /** No card number / CVV fields exist by design. simulateFailure is only honoured when enabled in config. */
    public record PaymentRequest(
            @NotNull Long bookingId,
            @NotNull PaymentMethod method,
            Boolean simulateFailure) {
    }

    public record PaymentResponse(Long id, String paymentReference, Long bookingId, BookingStatus bookingStatus,
                                  BigDecimal amount, PaymentMethod method, int attemptNumber,
                                  PaymentStatus status, LocalDateTime createdAt) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getId(), p.getPaymentReference(), p.getBooking().getId(),
                    p.getBooking().getStatus(), p.getAmount(), p.getMethod(), p.getAttemptNumber(),
                    p.getStatus(), p.getCreatedAt());
        }
    }
}
