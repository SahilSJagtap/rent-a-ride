package com.rentaride.dto;

import com.rentaride.entity.Review;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class ReviewDtos {

    private ReviewDtos() {
    }

    public record ReviewRequest(
            @NotNull Long bookingId,
            @NotNull @Min(1) @Max(5) Integer rating,
            @Size(max = 1000) String comment) {
    }

    public record ReviewResponse(Long id, Long bookingId, Long vehicleId, String customerName,
                                 int rating, String comment, LocalDateTime createdAt) {
        public static ReviewResponse from(Review r) {
            return new ReviewResponse(r.getId(), r.getBooking().getId(), r.getBooking().getVehicle().getId(),
                    r.getCustomer().getUser().getFullName(), r.getRating(), r.getComment(), r.getCreatedAt());
        }
    }

    public record RatingSummary(Long vehicleId, double averageRating, long totalReviews) {
    }
}
