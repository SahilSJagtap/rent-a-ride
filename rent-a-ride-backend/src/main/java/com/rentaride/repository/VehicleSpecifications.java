package com.rentaride.repository;

import com.rentaride.entity.*;
import com.rentaride.service.BookingPolicy;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class VehicleSpecifications {

    private VehicleSpecifications() {
    }

    /**
     * Public search: only ACTIVE vehicles of APPROVED vendors at ACTIVE pickup points.
     * When both dates are given, vehicles with a blocking booking that overlaps [pickupDate, returnDate) are excluded.
     */
    public static Specification<Vehicle> search(Long cityId, Long pickupPointId, VehicleCategory category,
                                                BigDecimal minPrice, BigDecimal maxPrice,
                                                LocalDate pickupDate, LocalDate returnDate,
                                                LocalDateTime pendingCutoff) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("status"), VehicleStatus.ACTIVE));
            predicates.add(cb.equal(root.get("vendor").get("approvalStatus"), ApprovalStatus.APPROVED));

            Join<Vehicle, PickupPoint> pickupPoint = root.join("pickupPoint");
            predicates.add(cb.isTrue(pickupPoint.get("active")));

            if (pickupPointId != null) {
                predicates.add(cb.equal(pickupPoint.get("id"), pickupPointId));
            }
            if (cityId != null) {
                predicates.add(cb.equal(pickupPoint.get("city").get("id"), cityId));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("dailyRate"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("dailyRate"), maxPrice));
            }

            if (pickupDate != null && returnDate != null) {
                Subquery<Long> conflict = query.subquery(Long.class);
                Root<Booking> booking = conflict.from(Booking.class);
                conflict.select(booking.<Long>get("id")).where(
                        cb.equal(booking.get("vehicle"), root),
                        cb.lessThan(booking.<LocalDateTime>get("pickupAt"), returnDate.atTime(BookingPolicy.PICKUP_TIME)),
                        cb.greaterThan(booking.<LocalDate>get("returnDate"), pickupDate),
                        cb.or(
                                cb.equal(booking.get("status"), BookingStatus.CONFIRMED),
                                cb.and(
                                        cb.equal(booking.get("status"), BookingStatus.PENDING_PAYMENT),
                                        cb.greaterThan(booking.<LocalDateTime>get("createdAt"), pendingCutoff))));
                predicates.add(cb.not(cb.exists(conflict)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
