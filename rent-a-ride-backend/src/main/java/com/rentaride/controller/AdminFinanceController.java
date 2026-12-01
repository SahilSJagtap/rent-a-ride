package com.rentaride.controller;

import com.rentaride.dto.FinanceDtos.*;
import com.rentaride.dto.PageResponse;
import com.rentaride.entity.FinancialStatus;
import com.rentaride.entity.PayoutStatus;
import com.rentaride.service.*;
import com.rentaride.util.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Everything under /api/admin/** is already restricted to ROLE_ADMIN in SecurityConfig. */
@RestController
@RequestMapping("/api/admin/finance")
@RequiredArgsConstructor
public class AdminFinanceController {

    private final CommissionService commissionService;
    private final FinanceReportingService reportingService;
    private final PayoutService payoutService;
    private final FinancialAdjustmentService adjustmentService;
    private final FinancialAuditService auditService;

    // ----- commission configuration -----
    @GetMapping("/commission")
    public CommissionConfigResponse activeCommission() {
        return commissionService.getActive();
    }

    @PutMapping("/commission")
    public CommissionConfigResponse updateCommission(@Valid @RequestBody UpdateCommissionRequest request) {
        return commissionService.updateRate(SecurityUtils.currentUserId(), request.ratePercent());
    }

    @GetMapping("/commission/history")
    public PageResponse<CommissionConfigResponse> commissionHistory(@RequestParam(defaultValue = "0") int page,
                                                                    @RequestParam(defaultValue = "20") int size) {
        return commissionService.history(page, size);
    }

    // ----- summaries -----
    @GetMapping("/summary")
    public AdminFinanceSummary summary() {
        return reportingService.adminSummary();
    }

    @GetMapping("/vendors")
    public List<EligibleVendorResponse> payoutEligibleVendors() {
        return reportingService.eligibleVendors();
    }

    @GetMapping("/vendors/{vendorId}/summary")
    public VendorFinanceSummary vendorSummary(@PathVariable Long vendorId) {
        return reportingService.summaryForVendorId(vendorId);
    }

    // ----- booking-level commission details -----
    @GetMapping("/bookings")
    public PageResponse<BookingFinancialResponse> bookingBreakdowns(
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) FinancialStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reportingService.breakdownAdmin(vendorId, status, page, size);
    }

    @GetMapping("/bookings/{bookingId}")
    public BookingFinancialResponse bookingBreakdown(@PathVariable Long bookingId) {
        return reportingService.breakdownByBooking(bookingId);
    }

    @PostMapping("/bookings/{bookingId}/refund")
    public BookingFinancialResponse recordRefund(@PathVariable Long bookingId,
                                                 @Valid @RequestBody RefundRequest request) {
        return adjustmentService.recordRefund(SecurityUtils.currentUserId(), bookingId, request.reason());
    }

    // ----- adjustments -----
    @PostMapping("/vendors/{vendorId}/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    public AdjustmentResponse createAdjustment(@PathVariable Long vendorId,
                                               @Valid @RequestBody AdjustmentRequest request) {
        return adjustmentService.createAdjustment(SecurityUtils.currentUserId(), vendorId, request);
    }

    @GetMapping("/vendors/{vendorId}/adjustments")
    public PageResponse<AdjustmentResponse> adjustments(@PathVariable Long vendorId,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        return adjustmentService.list(vendorId, page, size);
    }

    // ----- payouts -----
    @PostMapping("/vendors/{vendorId}/payouts")
    @ResponseStatus(HttpStatus.CREATED)
    public PayoutResponse initiatePayout(@PathVariable Long vendorId,
                                         @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                         @Valid @RequestBody InitiatePayoutRequest request) {
        return payoutService.initiate(SecurityUtils.currentUserId(), vendorId, request.amount(), idempotencyKey);
    }

    @GetMapping("/payouts")
    public PageResponse<PayoutResponse> payouts(@RequestParam(required = false) Long vendorId,
                                                @RequestParam(required = false) PayoutStatus status,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return payoutService.list(vendorId, status, page, size);
    }

    @GetMapping("/payouts/{id}")
    public PayoutResponse payout(@PathVariable Long id) {
        return payoutService.get(id);
    }

    @PutMapping("/payouts/{id}/complete")
    public PayoutResponse completePayout(@PathVariable Long id,
                                         @Valid @RequestBody(required = false) CompletePayoutRequest request) {
        String reference = request == null ? null : request.transferReference();
        return payoutService.complete(SecurityUtils.currentUserId(), id, reference);
    }

    @PutMapping("/payouts/{id}/fail")
    public PayoutResponse failPayout(@PathVariable Long id, @Valid @RequestBody FailPayoutRequest request) {
        return payoutService.fail(SecurityUtils.currentUserId(), id, request.reason());
    }

    @PutMapping("/payouts/{id}/retry")
    public PayoutResponse retryPayout(@PathVariable Long id) {
        return payoutService.retry(SecurityUtils.currentUserId(), id);
    }

    // ----- audit trail -----
    @GetMapping("/audit-log")
    public PageResponse<AuditLogResponse> auditLog(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return auditService.list(page, size);
    }
}
