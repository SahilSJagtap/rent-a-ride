package com.rentaride.controller;

import com.rentaride.dto.BookingDtos.BookingResponse;
import com.rentaride.dto.PageResponse;
import com.rentaride.dto.VehicleDtos.VehicleRequest;
import com.rentaride.dto.VehicleDtos.VehicleResponse;
import com.rentaride.dto.VendorDtos.VendorResponse;
import com.rentaride.service.BookingService;
import com.rentaride.service.VehicleService;
import com.rentaride.service.VendorService;
import com.rentaride.util.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** All endpoints require ROLE_VENDOR; vehicle changes additionally require APPROVED status (checked in the service). */
@RestController
@RequestMapping("/api/vendor")
@RequiredArgsConstructor
public class VendorController {

    private final VendorService vendorService;
    private final VehicleService vehicleService;
    private final BookingService bookingService;

    @GetMapping("/profile")
    public VendorResponse profile() {
        return vendorService.myProfile(SecurityUtils.currentUserId());
    }

    @PostMapping("/vehicles")
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse addVehicle(@Valid @RequestBody VehicleRequest request) {
        return vehicleService.create(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/vehicles")
    public PageResponse<VehicleResponse> myVehicles(@RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return vehicleService.listMine(SecurityUtils.currentUserId(), page, size);
    }

    @PutMapping("/vehicles/{id}")
    public VehicleResponse updateVehicle(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        return vehicleService.update(SecurityUtils.currentUserId(), id, request);
    }

    @DeleteMapping("/vehicles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeVehicle(@PathVariable Long id) {
        vehicleService.remove(SecurityUtils.currentUserId(), id);
    }

    @GetMapping("/bookings")
    public PageResponse<BookingResponse> bookings(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return bookingService.listForVendor(SecurityUtils.currentUserId(), page, size);
    }

    @PostMapping("/bookings/{id}/complete")
    public BookingResponse complete(@PathVariable Long id) {
        return bookingService.complete(SecurityUtils.currentUserId(), id);
    }
}
