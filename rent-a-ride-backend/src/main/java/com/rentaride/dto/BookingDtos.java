package com.rentaride.dto;

import com.rentaride.entity.Booking;
import com.rentaride.entity.BookingStatus;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class BookingDtos {

    private BookingDtos() {
    }

    /** Pickup is always 10:00 AM local time, so only dates are accepted. */
    public record CreateBookingRequest(
            @NotNull Long vehicleId,
            @NotNull LocalDate pickupDate,
            @NotNull LocalDate returnDate) {
    }

    public record BookingResponse(Long id, String bookingReference,
                                  Long vehicleId, String vehicleName, String registrationNumber,
                                  Long customerId, String customerName,
                                  Long pickupPointId, String pickupPointName,
                                  LocalDateTime pickupAt, LocalDate returnDate,
                                  int billableDays, BigDecimal dailyRateSnapshot, BigDecimal totalAmount,
                                  BookingStatus status, LocalDateTime cancelledAt, LocalDateTime createdAt) {
        public static BookingResponse from(Booking b) {
            return new BookingResponse(b.getId(), b.getBookingReference(),
                    b.getVehicle().getId(), b.getVehicle().getBrand() + " " + b.getVehicle().getModel(),
                    b.getVehicle().getRegistrationNumber(),
                    b.getCustomer().getId(), b.getCustomer().getUser().getFullName(),
                    b.getPickupPoint().getId(), b.getPickupPoint().getName(),
                    b.getPickupAt(), b.getReturnDate(), b.getBillableDays(),
                    b.getDailyRateSnapshot(), b.getTotalAmount(), b.getStatus(),
                    b.getCancelledAt(), b.getCreatedAt());
        }
    }
}
