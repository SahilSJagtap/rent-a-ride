package com.rentaride.dto;

import com.rentaride.entity.UserStatus;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record UpdateUserStatusRequest(@NotNull UserStatus status) {
    }

    public record StatsResponse(long totalUsers, long totalCustomers, long totalVendors, long pendingVendors,
                                long totalVehicles, long totalBookings, long confirmedBookings,
                                long completedBookings, long cancelledBookings, BigDecimal totalRevenue) {
    }
}
