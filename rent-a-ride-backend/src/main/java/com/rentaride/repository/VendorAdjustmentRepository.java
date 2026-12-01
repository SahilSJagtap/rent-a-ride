package com.rentaride.repository;

import com.rentaride.entity.VendorAdjustment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface VendorAdjustmentRepository extends JpaRepository<VendorAdjustment, Long> {

    Page<VendorAdjustment> findByVendorId(Long vendorId, Pageable pageable);

    @Query("select sum(a.amount) from VendorAdjustment a where a.vendor.id = :vendorId")
    BigDecimal sumForVendor(@Param("vendorId") Long vendorId);

    @Query("select sum(a.amount) from VendorAdjustment a")
    BigDecimal sumAll();

    /** Rows: [vendorId, sum(amount)] */
    @Query("select a.vendor.id, sum(a.amount) from VendorAdjustment a group by a.vendor.id")
    List<Object[]> sumByVendor();
}
