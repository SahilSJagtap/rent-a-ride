package com.rentaride.service;

import com.rentaride.dto.FinanceDtos.AdminFinanceSummary;
import com.rentaride.dto.FinanceDtos.BookingFinancialResponse;
import com.rentaride.dto.FinanceDtos.EligibleVendorResponse;
import com.rentaride.dto.FinanceDtos.VendorFinanceSummary;
import com.rentaride.dto.PageResponse;
import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.BookingFinancialRepository;
import com.rentaride.repository.VendorAdjustmentRepository;
import com.rentaride.repository.VendorPayoutRepository;
import com.rentaride.repository.VendorRepository;
import com.rentaride.util.FinanceAggregator;
import com.rentaride.util.FinanceAggregator.Row;
import com.rentaride.util.FinanceAggregator.Totals;
import com.rentaride.util.Paging;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/** Read-side calculations. Balances are always derived from the tables; nothing is stored redundantly. */
@Service
@RequiredArgsConstructor
public class FinanceReportingService {

    private final BookingFinancialRepository bookingFinancialRepository;
    private final VendorPayoutRepository payoutRepository;
    private final VendorAdjustmentRepository adjustmentRepository;
    private final VendorRepository vendorRepository;
    private final CommissionService commissionService;

    // ---------------- vendor summary ----------------

    /** Core calculation, also used by PayoutService while it holds the vendor row lock. */
    public VendorFinanceSummary summaryFor(Vendor vendor) {
        Long vendorId = vendor.getId();
        Totals t = FinanceAggregator.totals(toRows(bookingFinancialRepository.aggregateByVendor(vendorId)));
        Map<PayoutStatus, BigDecimal> payouts = toStatusMap(payoutRepository.sumByStatusForVendor(vendorId));
        BigDecimal adjustments = FinanceAggregator.nz(adjustmentRepository.sumForVendor(vendorId));

        BigDecimal paid = payouts.getOrDefault(PayoutStatus.PAID, FinanceAggregator.zero());
        BigDecimal reserved = payouts.getOrDefault(PayoutStatus.INITIATED, FinanceAggregator.zero());
        BigDecimal failed = payouts.getOrDefault(PayoutStatus.FAILED, FinanceAggregator.zero());

        return new VendorFinanceSummary(vendorId, vendor.getBusinessName(),
                t.grossAll(), t.refundedGross(), t.commission(), t.earnings(),
                t.pending(), t.held(), t.eligible(), adjustments,
                paid, reserved, failed,
                FinanceAggregator.outstanding(t.eligible(), adjustments, paid, reserved));
    }

    @Transactional(readOnly = true)
    public VendorFinanceSummary summaryForVendorId(Long vendorId) {
        return summaryFor(requireVendor(vendorId));
    }

    /** Vendor identity always comes from the authenticated user, never from a request parameter. */
    @Transactional(readOnly = true)
    public VendorFinanceSummary summaryForUser(Long userId) {
        return summaryFor(requireVendorByUser(userId));
    }

    // ---------------- admin summary ----------------

    @Transactional(readOnly = true)
    public AdminFinanceSummary adminSummary() {
        Totals t = FinanceAggregator.totals(toRows(bookingFinancialRepository.aggregateAll()));
        Map<PayoutStatus, BigDecimal> payouts = toStatusMap(payoutRepository.sumByStatusAll());
        BigDecimal adjustments = FinanceAggregator.nz(adjustmentRepository.sumAll());
        BigDecimal paid = payouts.getOrDefault(PayoutStatus.PAID, FinanceAggregator.zero());
        BigDecimal reserved = payouts.getOrDefault(PayoutStatus.INITIATED, FinanceAggregator.zero());
        BigDecimal failed = payouts.getOrDefault(PayoutStatus.FAILED, FinanceAggregator.zero());

        return new AdminFinanceSummary(commissionService.currentRatePercent(),
                t.grossAll(), t.refundedGross(), t.commission(), t.earnings(),
                t.pending(), t.held(), t.eligible(), adjustments,
                paid, reserved, failed,
                FinanceAggregator.balance(t.eligible(), adjustments, paid, reserved));
    }

    /** Vendors that are approved, active and have a positive outstanding balance, largest first. */
    @Transactional(readOnly = true)
    public List<EligibleVendorResponse> eligibleVendors() {
        Map<Long, BigDecimal> eligible = toLongMap(bookingFinancialRepository.eligibleByVendor());
        if (eligible.isEmpty()) {
            return List.of();
        }
        Map<Long, BigDecimal> adjustments = toLongMap(adjustmentRepository.sumByVendor());
        Map<Long, BigDecimal> committed = toLongMap(
                payoutRepository.sumByVendorForStatuses(List.of(PayoutStatus.PAID, PayoutStatus.INITIATED)));
        Map<Long, Vendor> vendors = vendorRepository.findAllById(eligible.keySet()).stream()
                .collect(Collectors.toMap(Vendor::getId, v -> v));

        List<EligibleVendorResponse> result = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> e : eligible.entrySet()) {
            Vendor vendor = vendors.get(e.getKey());
            if (vendor == null || vendor.getApprovalStatus() != ApprovalStatus.APPROVED
                    || vendor.getUser().getStatus() != UserStatus.ACTIVE) {
                continue;
            }
            BigDecimal adj = adjustments.getOrDefault(e.getKey(), FinanceAggregator.zero());
            BigDecimal paidOrReserved = committed.getOrDefault(e.getKey(), FinanceAggregator.zero());
            BigDecimal outstanding = FinanceAggregator.outstanding(e.getValue(), adj, paidOrReserved,
                    FinanceAggregator.zero());
            if (outstanding.signum() > 0) {
                result.add(new EligibleVendorResponse(vendor.getId(), vendor.getBusinessName(),
                        vendor.getUser().getEmail(), e.getValue(), adj, paidOrReserved, outstanding));
            }
        }
        result.sort(Comparator.comparing(EligibleVendorResponse::outstandingPayable).reversed());
        return result;
    }

    // ---------------- booking-level breakdowns ----------------

    @Transactional(readOnly = true)
    public PageResponse<BookingFinancialResponse> breakdownForUser(Long userId, int page, int size) {
        Vendor vendor = requireVendorByUser(userId);
        return PageResponse.of(bookingFinancialRepository.findByVendorId(vendor.getId(), Paging.of(page, size))
                .map(BookingFinancialResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingFinancialResponse> breakdownAdmin(Long vendorId, FinancialStatus status,
                                                                 int page, int size) {
        Specification<BookingFinancial> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (vendorId != null) {
                predicates.add(cb.equal(root.get("vendor").get("id"), vendorId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.of(bookingFinancialRepository.findAll(spec, Paging.of(page, size))
                .map(BookingFinancialResponse::from));
    }

    @Transactional(readOnly = true)
    public BookingFinancialResponse breakdownByBooking(Long bookingId) {
        return bookingFinancialRepository.findByBookingId(bookingId)
                .map(BookingFinancialResponse::from)
                .orElseThrow(() -> ApiException.notFound("No financial record for this booking"));
    }

    // ---------------- helpers ----------------

    private Vendor requireVendor(Long vendorId) {
        return vendorRepository.findById(vendorId).orElseThrow(() -> ApiException.notFound("Vendor not found"));
    }

    private Vendor requireVendorByUser(Long userId) {
        return vendorRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No vendor profile for this account"));
    }

    private static List<Row> toRows(List<Object[]> raw) {
        List<Row> rows = new ArrayList<>();
        for (Object[] o : raw) {
            rows.add(new Row((FinancialStatus) o[0], (BookingStatus) o[1],
                    FinanceAggregator.nz((BigDecimal) o[2]), FinanceAggregator.nz((BigDecimal) o[3]),
                    FinanceAggregator.nz((BigDecimal) o[4])));
        }
        return rows;
    }

    private static Map<PayoutStatus, BigDecimal> toStatusMap(List<Object[]> raw) {
        Map<PayoutStatus, BigDecimal> map = new EnumMap<>(PayoutStatus.class);
        for (Object[] o : raw) {
            map.put((PayoutStatus) o[0], FinanceAggregator.nz((BigDecimal) o[1]));
        }
        return map;
    }

    private static Map<Long, BigDecimal> toLongMap(List<Object[]> raw) {
        Map<Long, BigDecimal> map = new LinkedHashMap<>();
        for (Object[] o : raw) {
            map.put((Long) o[0], FinanceAggregator.nz((BigDecimal) o[1]));
        }
        return map;
    }
}
