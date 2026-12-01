package com.rentaride.service;

import com.rentaride.dto.PageResponse;
import com.rentaride.dto.ReviewDtos.RatingSummary;
import com.rentaride.dto.ReviewDtos.ReviewRequest;
import com.rentaride.dto.ReviewDtos.ReviewResponse;
import com.rentaride.entity.Booking;
import com.rentaride.entity.BookingStatus;
import com.rentaride.entity.Customer;
import com.rentaride.entity.Review;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.BookingRepository;
import com.rentaride.repository.CustomerRepository;
import com.rentaride.repository.ReviewRepository;
import com.rentaride.repository.VehicleRepository;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;

    @Transactional
    public ReviewResponse create(Long userId, ReviewRequest req) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No customer profile for this account"));
        Booking booking = bookingRepository.findById(req.bookingId())
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.notFound("Booking not found");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw ApiException.conflict("Only completed rentals can be reviewed");
        }
        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw ApiException.conflict("This booking has already been reviewed");
        }
        Review review = new Review();
        review.setBooking(booking);
        review.setCustomer(customer);   // always the booking's customer
        review.setRating(req.rating());
        review.setComment(req.comment() == null || req.comment().isBlank() ? null : req.comment().trim());
        return ReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listForVehicle(Long vehicleId, int page, int size) {
        requireVehicle(vehicleId);
        return PageResponse.of(reviewRepository.findByBookingVehicleId(vehicleId, Paging.of(page, size))
                .map(ReviewResponse::from));
    }

    @Transactional(readOnly = true)
    public RatingSummary summary(Long vehicleId) {
        requireVehicle(vehicleId);
        Double avg = reviewRepository.findAverageRating(vehicleId);
        double rounded = avg == null ? 0.0 : Math.round(avg * 100.0) / 100.0;
        return new RatingSummary(vehicleId, rounded, reviewRepository.countByBookingVehicleId(vehicleId));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listAll(int page, int size) {
        return PageResponse.of(reviewRepository.findAll(Paging.of(page, size)).map(ReviewResponse::from));
    }

    private void requireVehicle(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw ApiException.notFound("Vehicle not found");
        }
    }
}
