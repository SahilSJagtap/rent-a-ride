package com.rentaride.repository;

import com.rentaride.entity.Booking;
import com.rentaride.entity.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Page<Booking> findByCustomerId(Long customerId, Pageable pageable);

    Page<Booking> findByVehicleVendorId(Long vendorId, Pageable pageable);

    Page<Booking> findByStatus(BookingStatus status, Pageable pageable);

    long countByStatus(BookingStatus status);

    boolean existsByVehicleIdAndStatusInAndReturnDateGreaterThanEqual(
            Long vehicleId, Collection<BookingStatus> statuses, LocalDate date);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    /**
     * Overlap test for half-open ranges [pickup, return).
     * Every pickup is at 10:00, so "existing.pickupAt < newReturn@10:00" is the same as
     * "existing pickup date < new return date". Back-to-back bookings (return D, next pickup D) do NOT conflict.
     * Blocking bookings: CONFIRMED, plus PENDING_PAYMENT that are still inside the payment window.
     */
    @Query("""
            select count(b) > 0 from Booking b
            where b.vehicle.id = :vehicleId
              and b.pickupAt < :newReturnStart
              and b.returnDate > :newPickupDate
              and (b.status = com.rentaride.entity.BookingStatus.CONFIRMED
                   or (b.status = com.rentaride.entity.BookingStatus.PENDING_PAYMENT
                       and b.createdAt > :pendingCutoff))
            """)
    boolean existsConflict(@Param("vehicleId") Long vehicleId,
                           @Param("newPickupDate") LocalDate newPickupDate,
                           @Param("newReturnStart") LocalDateTime newReturnStart,
                           @Param("pendingCutoff") LocalDateTime pendingCutoff);

    /** Releases vehicles held by unpaid bookings whose payment window has passed. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Booking b
               set b.status = com.rentaride.entity.BookingStatus.CANCELLED,
                   b.cancelledAt = :now,
                   b.updatedAt = :now
             where b.status = com.rentaride.entity.BookingStatus.PENDING_PAYMENT
               and b.createdAt <= :cutoff
            """)
    int expireStale(@Param("now") LocalDateTime now, @Param("cutoff") LocalDateTime cutoff);
}
