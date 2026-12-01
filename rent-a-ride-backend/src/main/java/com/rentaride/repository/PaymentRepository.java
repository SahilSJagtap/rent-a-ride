package com.rentaride.repository;

import com.rentaride.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByBookingIdOrderByAttemptNumberAsc(Long bookingId);

    @Query("select coalesce(max(p.attemptNumber), 0) from Payment p where p.booking.id = :bookingId")
    int findMaxAttemptNumber(@Param("bookingId") Long bookingId);

    @Query("select sum(p.amount) from Payment p where p.status = com.rentaride.entity.PaymentStatus.SUCCESS")
    BigDecimal sumSuccessfulAmount();
}
