package com.rentaride.repository;

import com.rentaride.entity.BookingFinancial;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookingFinancialRepository
        extends JpaRepository<BookingFinancial, Long>, JpaSpecificationExecutor<BookingFinancial> {

    Optional<BookingFinancial> findByBookingId(Long bookingId);

    Page<BookingFinancial> findByVendorId(Long vendorId, Pageable pageable);

    /** Rows: [FinancialStatus, BookingStatus, sum(gross), sum(commission), sum(vendorEarning)] */
    @Query("""
            select bf.status, b.status, sum(bf.grossAmount), sum(bf.commissionAmount), sum(bf.vendorEarning)
              from BookingFinancial bf join bf.booking b
             where bf.vendor.id = :vendorId
             group by bf.status, b.status
            """)
    List<Object[]> aggregateByVendor(@Param("vendorId") Long vendorId);

    @Query("""
            select bf.status, b.status, sum(bf.grossAmount), sum(bf.commissionAmount), sum(bf.vendorEarning)
              from BookingFinancial bf join bf.booking b
             group by bf.status, b.status
            """)
    List<Object[]> aggregateAll();

    /** Rows: [vendorId, sum(vendorEarning)] of RECORDED financials whose booking is COMPLETED. */
    @Query("""
            select bf.vendor.id, sum(bf.vendorEarning)
              from BookingFinancial bf join bf.booking b
             where bf.status = com.rentaride.entity.FinancialStatus.RECORDED
               and b.status = com.rentaride.entity.BookingStatus.COMPLETED
             group by bf.vendor.id
            """)
    List<Object[]> eligibleByVendor();
}
