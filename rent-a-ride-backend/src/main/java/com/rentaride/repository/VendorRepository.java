package com.rentaride.repository;

import com.rentaride.entity.ApprovalStatus;
import com.rentaride.entity.Vendor;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VendorRepository extends JpaRepository<Vendor, Long> {
    Optional<Vendor> findByUserId(Long userId);

    Page<Vendor> findByApprovalStatus(ApprovalStatus status, Pageable pageable);

    long countByApprovalStatus(ApprovalStatus status);

    /** NEW (finance module): SELECT ... FOR UPDATE on the vendor row, serialises payouts/adjustments per vendor. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vendor v where v.id = :id")
    Optional<Vendor> findByIdForUpdate(@Param("id") Long id);
}
