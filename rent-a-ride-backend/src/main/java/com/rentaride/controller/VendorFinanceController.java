package com.rentaride.controller;

import com.rentaride.dto.FinanceDtos.BookingFinancialResponse;
import com.rentaride.dto.FinanceDtos.VendorFinanceSummary;
import com.rentaride.dto.FinanceDtos.VendorPayoutResponse;
import com.rentaride.dto.PageResponse;
import com.rentaride.service.FinanceReportingService;
import com.rentaride.service.PayoutService;
import com.rentaride.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * ROLE_VENDOR only (SecurityConfig). The vendor is ALWAYS derived from the JWT user id,
 * so there is deliberately no vendorId parameter anywhere in this controller.
 */
@RestController
@RequestMapping("/api/vendor/finance")
@RequiredArgsConstructor
public class VendorFinanceController {

    private final FinanceReportingService reportingService;
    private final PayoutService payoutService;

    @GetMapping("/summary")
    public VendorFinanceSummary summary() {
        return reportingService.summaryForUser(SecurityUtils.currentUserId());
    }

    @GetMapping("/bookings")
    public PageResponse<BookingFinancialResponse> bookings(@RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return reportingService.breakdownForUser(SecurityUtils.currentUserId(), page, size);
    }

    @GetMapping("/payouts")
    public PageResponse<VendorPayoutResponse> payouts(@RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return payoutService.listForVendorUser(SecurityUtils.currentUserId(), page, size);
    }

    @GetMapping("/payouts/{id}")
    public VendorPayoutResponse payout(@PathVariable Long id) {
        return payoutService.getForVendorUser(SecurityUtils.currentUserId(), id);
    }
}
