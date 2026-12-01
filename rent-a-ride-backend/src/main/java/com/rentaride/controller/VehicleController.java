package com.rentaride.controller;

import com.rentaride.dto.PageResponse;
import com.rentaride.dto.ReviewDtos.RatingSummary;
import com.rentaride.dto.ReviewDtos.ReviewResponse;
import com.rentaride.dto.VehicleDtos.VehicleResponse;
import com.rentaride.entity.VehicleCategory;
import com.rentaride.service.ReviewService;
import com.rentaride.service.VehicleService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Public, read-only vehicle endpoints (no login needed). */
@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;
    private final ReviewService reviewService;

    @GetMapping("/search")
    public PageResponse<VehicleResponse> search(
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) Long pickupPointId,
            @RequestParam(required = false) VehicleCategory category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate pickupDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate returnDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return vehicleService.search(cityId, pickupPointId, category, minPrice, maxPrice,
                pickupDate, returnDate, page, size);
    }

    @GetMapping("/{id}")
    public VehicleResponse get(@PathVariable Long id) {
        return vehicleService.getPublic(id);
    }

    @GetMapping("/{id}/reviews")
    public PageResponse<ReviewResponse> reviews(@PathVariable Long id,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return reviewService.listForVehicle(id, page, size);
    }

    @GetMapping("/{id}/rating")
    public RatingSummary rating(@PathVariable Long id) {
        return reviewService.summary(id);
    }
}
