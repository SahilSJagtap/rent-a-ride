package com.rentaride.controller;

import com.rentaride.dto.AdminDtos.StatsResponse;
import com.rentaride.dto.AdminDtos.UpdateUserStatusRequest;
import com.rentaride.dto.BookingDtos.BookingResponse;
import com.rentaride.dto.LocationDtos.CityRequest;
import com.rentaride.dto.LocationDtos.CityResponse;
import com.rentaride.dto.LocationDtos.PickupPointRequest;
import com.rentaride.dto.LocationDtos.PickupPointResponse;
import com.rentaride.dto.PageResponse;
import com.rentaride.dto.PaymentDtos.PaymentResponse;
import com.rentaride.dto.ReviewDtos.ReviewResponse;
import com.rentaride.dto.UserDtos.UserResponse;
import com.rentaride.dto.VehicleDtos.VehicleResponse;
import com.rentaride.dto.VendorDtos.VendorResponse;
import com.rentaride.entity.ApprovalStatus;
import com.rentaride.entity.BookingStatus;
import com.rentaride.service.*;
import com.rentaride.util.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Everything under /api/admin requires ROLE_ADMIN (enforced in SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final LocationService locationService;
    private final VendorService vendorService;
    private final VehicleService vehicleService;
    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final ReviewService reviewService;

    @GetMapping("/stats")
    public StatsResponse stats() {
        return adminService.stats();
    }

    // ----- users -----
    @GetMapping("/users")
    public PageResponse<UserResponse> users(@RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return adminService.listUsers(page, size);
    }

    @PutMapping("/users/{id}/status")
    public UserResponse updateUserStatus(@PathVariable Long id, @Valid @RequestBody UpdateUserStatusRequest request) {
        return adminService.updateUserStatus(SecurityUtils.currentUserId(), id, request.status());
    }

    // ----- cities & pickup points -----
    @PostMapping("/cities")
    @ResponseStatus(HttpStatus.CREATED)
    public CityResponse createCity(@Valid @RequestBody CityRequest request) {
        return locationService.createCity(request);
    }

    @PutMapping("/cities/{id}")
    public CityResponse updateCity(@PathVariable Long id, @Valid @RequestBody CityRequest request) {
        return locationService.updateCity(id, request);
    }

    @PostMapping("/pickup-points")
    @ResponseStatus(HttpStatus.CREATED)
    public PickupPointResponse createPickupPoint(@Valid @RequestBody PickupPointRequest request) {
        return locationService.createPickupPoint(request);
    }

    @PutMapping("/pickup-points/{id}")
    public PickupPointResponse updatePickupPoint(@PathVariable Long id, @Valid @RequestBody PickupPointRequest request) {
        return locationService.updatePickupPoint(id, request);
    }

    // ----- vendors -----
    @GetMapping("/vendors")
    public PageResponse<VendorResponse> vendors(@RequestParam(required = false) ApprovalStatus status,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return vendorService.list(status, page, size);
    }

    @PutMapping("/vendors/{id}/approve")
    public VendorResponse approveVendor(@PathVariable Long id) {
        return vendorService.approve(id, SecurityUtils.currentUserId());
    }

    @PutMapping("/vendors/{id}/reject")
    public VendorResponse rejectVendor(@PathVariable Long id) {
        return vendorService.reject(id, SecurityUtils.currentUserId());
    }

    // ----- vehicles -----
    @GetMapping("/vehicles")
    public PageResponse<VehicleResponse> vehicles(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return vehicleService.listAll(page, size);
    }

    @PutMapping("/vehicles/{id}/suspend")
    public VehicleResponse suspendVehicle(@PathVariable Long id) {
        return vehicleService.suspend(id);
    }

    @PutMapping("/vehicles/{id}/reinstate")
    public VehicleResponse reinstateVehicle(@PathVariable Long id) {
        return vehicleService.reinstate(id);
    }

    // ----- monitoring -----
    @GetMapping("/bookings")
    public PageResponse<BookingResponse> bookings(@RequestParam(required = false) BookingStatus status,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return bookingService.listAll(status, page, size);
    }

    @GetMapping("/payments")
    public PageResponse<PaymentResponse> payments(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return paymentService.listAll(page, size);
    }

    @GetMapping("/reviews")
    public PageResponse<ReviewResponse> reviews(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return reviewService.listAll(page, size);
    }
}
