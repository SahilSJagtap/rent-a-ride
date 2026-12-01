package com.rentaride.service;

import com.rentaride.dto.PageResponse;
import com.rentaride.dto.VehicleDtos.VehicleRequest;
import com.rentaride.dto.VehicleDtos.VehicleResponse;
import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.BookingRepository;
import com.rentaride.repository.PickupPointRepository;
import com.rentaride.repository.VehicleRepository;
import com.rentaride.repository.VehicleSpecifications;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final PickupPointRepository pickupPointRepository;
    private final BookingRepository bookingRepository;
    private final VendorService vendorService;
    private final BookingPolicy policy;

    // ---------------- vendor operations ----------------

    @Transactional
    public VehicleResponse create(Long userId, VehicleRequest req) {
        Vendor vendor = vendorService.requireApprovedVendor(userId);
        PickupPoint pickupPoint = requireActivePickupPoint(req.pickupPointId());
        String registration = normalizeRegistration(req.registrationNumber());
        if (vehicleRepository.existsByRegistrationNumberIgnoreCase(registration)) {
            throw ApiException.conflict("A vehicle with this registration number already exists");
        }
        Vehicle vehicle = new Vehicle();
        vehicle.setVendor(vendor);
        apply(vehicle, req, pickupPoint, registration);
        vehicle.setStatus(vendorStatus(req.status(), VehicleStatus.ACTIVE));
        return VehicleResponse.from(vehicleRepository.save(vehicle));
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> listMine(Long userId, int page, int size) {
        Vendor vendor = vendorService.requireVendor(userId);
        return PageResponse.of(vehicleRepository.findByVendorId(vendor.getId(), Paging.of(page, size))
                .map(VehicleResponse::from));
    }

    @Transactional
    public VehicleResponse update(Long userId, Long vehicleId, VehicleRequest req) {
        Vendor vendor = vendorService.requireApprovedVendor(userId);
        Vehicle vehicle = requireOwned(vendor, vehicleId);
        if (vehicle.getStatus() == VehicleStatus.SUSPENDED) {
            throw ApiException.forbidden("This vehicle is suspended by an administrator and cannot be modified");
        }
        PickupPoint pickupPoint = requireActivePickupPoint(req.pickupPointId());
        String registration = normalizeRegistration(req.registrationNumber());
        if (vehicleRepository.existsByRegistrationNumberIgnoreCaseAndIdNot(registration, vehicleId)) {
            throw ApiException.conflict("A vehicle with this registration number already exists");
        }
        apply(vehicle, req, pickupPoint, registration);
        // Changing dailyRate never touches existing bookings: they hold their own daily_rate_snapshot.
        vehicle.setStatus(vendorStatus(req.status(), vehicle.getStatus()));
        return VehicleResponse.from(vehicle);
    }

    /** "Remove" is a soft delete (status INACTIVE) so booking history stays intact. */
    @Transactional
    public void remove(Long userId, Long vehicleId) {
        Vendor vendor = vendorService.requireApprovedVendor(userId);
        Vehicle vehicle = requireOwned(vendor, vehicleId);
        boolean hasUpcoming = bookingRepository.existsByVehicleIdAndStatusInAndReturnDateGreaterThanEqual(
                vehicleId, List.of(BookingStatus.CONFIRMED, BookingStatus.PENDING_PAYMENT), policy.today());
        if (hasUpcoming) {
            throw ApiException.conflict("Vehicle has active or upcoming bookings and cannot be removed");
        }
        vehicle.setStatus(VehicleStatus.INACTIVE);
    }

    // ---------------- public / customer ----------------

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> search(Long cityId, Long pickupPointId, VehicleCategory category,
                                                BigDecimal minPrice, BigDecimal maxPrice,
                                                LocalDate pickupDate, LocalDate returnDate,
                                                int page, int size) {
        if ((pickupDate == null) != (returnDate == null)) {
            throw ApiException.badRequest("Provide both pickupDate and returnDate, or neither");
        }
        if (pickupDate != null) {
            policy.billableDays(pickupDate, returnDate);   // validates return > pickup
            if (pickupDate.isBefore(policy.today())) {
                throw ApiException.badRequest("Pickup date cannot be in the past");
            }
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw ApiException.badRequest("minPrice cannot be greater than maxPrice");
        }
        var spec = VehicleSpecifications.search(cityId, pickupPointId, category, minPrice, maxPrice,
                pickupDate, returnDate, policy.pendingCutoff());
        return PageResponse.of(vehicleRepository.findAll(spec, Paging.of(page, size)).map(VehicleResponse::from));
    }

    @Transactional(readOnly = true)
    public VehicleResponse getPublic(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id).orElseThrow(() -> ApiException.notFound("Vehicle not found"));
        if (vehicle.getStatus() != VehicleStatus.ACTIVE
                || vehicle.getVendor().getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw ApiException.notFound("Vehicle not found");
        }
        return VehicleResponse.from(vehicle);
    }

    // ---------------- admin ----------------

    @Transactional(readOnly = true)
    public PageResponse<VehicleResponse> listAll(int page, int size) {
        return PageResponse.of(vehicleRepository.findAll(Paging.of(page, size)).map(VehicleResponse::from));
    }

    @Transactional
    public VehicleResponse suspend(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id).orElseThrow(() -> ApiException.notFound("Vehicle not found"));
        vehicle.setStatus(VehicleStatus.SUSPENDED);
        return VehicleResponse.from(vehicle);
    }

    @Transactional
    public VehicleResponse reinstate(Long id) {
        Vehicle vehicle = vehicleRepository.findById(id).orElseThrow(() -> ApiException.notFound("Vehicle not found"));
        if (vehicle.getStatus() != VehicleStatus.SUSPENDED) {
            throw ApiException.conflict("Vehicle is not suspended");
        }
        vehicle.setStatus(VehicleStatus.INACTIVE);   // vendor re-activates it when ready
        return VehicleResponse.from(vehicle);
    }

    // ---------------- helpers ----------------

    private Vehicle requireOwned(Vendor vendor, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> ApiException.notFound("Vehicle not found"));
        if (!vehicle.getVendor().getId().equals(vendor.getId())) {
            throw ApiException.notFound("Vehicle not found");   // do not reveal other vendors' vehicles
        }
        return vehicle;
    }

    private PickupPoint requireActivePickupPoint(Long id) {
        PickupPoint point = pickupPointRepository.findById(id)
                .orElseThrow(() -> ApiException.badRequest("Pickup point does not exist"));
        if (!point.isActive() || !point.getCity().isActive()) {
            throw ApiException.badRequest("Pickup point is not active");
        }
        return point;
    }

    private void apply(Vehicle v, VehicleRequest req, PickupPoint point, String registration) {
        v.setPickupPoint(point);
        v.setRegistrationNumber(registration);
        v.setBrand(req.brand().trim());
        v.setModel(req.model().trim());
        v.setCategory(req.category());
        v.setDailyRate(req.dailyRate());
        v.setImageUrl(req.imageUrl() == null || req.imageUrl().isBlank() ? null : req.imageUrl().trim());
        v.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
    }

    private VehicleStatus vendorStatus(VehicleStatus requested, VehicleStatus fallback) {
        if (requested == null) {
            return fallback;
        }
        if (requested == VehicleStatus.SUSPENDED) {
            throw ApiException.forbidden("Only administrators can suspend a vehicle");
        }
        return requested;
    }

    private String normalizeRegistration(String raw) {
        return raw.trim().toUpperCase();
    }
}
