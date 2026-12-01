package com.rentaride.repository;

import com.rentaride.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBookingId(Long bookingId);

    Page<Review> findByBookingVehicleId(Long vehicleId, Pageable pageable);

    long countByBookingVehicleId(Long vehicleId);

    @Query("select avg(r.rating) from Review r where r.booking.vehicle.id = :vehicleId")
    Double findAverageRating(@Param("vehicleId") Long vehicleId);
}
