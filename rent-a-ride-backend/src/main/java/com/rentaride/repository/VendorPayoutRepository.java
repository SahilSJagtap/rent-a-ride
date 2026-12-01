package com.rentaride.repository;

import com.rentaride.entity.PayoutStatus;
import com.rentaride.entity.VendorPayout;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface VendorPayoutRepository
        extends JpaRepository<VendorPayout, Long>, JpaSpecificationExecutor<VendorPayout> {

    Optional<VendorPayout> findByIdempotencyKey(String idempotencyKey);

    Page<VendorPayout> findByVendorId(Long vendorId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from VendorPayout p where p.id = :id")
    Optional<VendorPayout> findByIdForUpdate(@Param("id") Long id);

    /** Rows: [PayoutStatus, sum(amount)] */
    @Query("select p.status, sum(p.amount) from VendorPayout p where p.vendor.id = :vendorId group by p.status")
    List<Object[]> sumByStatusForVendor(@Param("vendorId") Long vendorId);

    @Query("select p.status, sum(p.amount) from VendorPayout p group by p.status")
    List<Object[]> sumByStatusAll();

    /** Rows: [vendorId, sum(amount)] for the given statuses. */
    @Query("select p.vendor.id, sum(p.amount) from VendorPayout p where p.status in :statuses group by p.vendor.id")
    List<Object[]> sumByVendorForStatuses(@Param("statuses") Collection<PayoutStatus> statuses);
}
