package com.rentaride.service;

import com.rentaride.dto.BookingDtos.BookingResponse;
import com.rentaride.dto.BookingDtos.CreateBookingRequest;
import com.rentaride.dto.PageResponse;
import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.BookingRepository;
import com.rentaride.repository.CustomerRepository;
import com.rentaride.repository.VehicleRepository;
import com.rentaride.repository.VendorRepository;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final VendorRepository vendorRepository;
    private final BookingPolicy policy;

    /**
     * Concurrency: the vehicle row is locked (SELECT ... FOR UPDATE) for the whole transaction,
     * so two requests for the same vehicle are processed one after the other and the second one
     * sees the first booking in the overlap check.
     */
    @Transactional
    public BookingResponse create(Long userId, CreateBookingRequest req) {
        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No customer profile for this account"));

        LocalDate pickupDate = req.pickupDate();
        LocalDate returnDate = req.returnDate();
        int days = policy.billableDays(pickupDate, returnDate);
        LocalDateTime pickupAt = policy.pickupAt(pickupDate);
        if (!pickupAt.isAfter(policy.now())) {
            throw ApiException.badRequest("Pickup time (10:00 AM) must be in the future");
        }

        Vehicle vehicle = vehicleRepository.findByIdForUpdate(req.vehicleId())
                .orElseThrow(() -> ApiException.notFound("Vehicle not found"));
        PickupPoint pickupPoint = vehicle.getPickupPoint();
        if (vehicle.getStatus() != VehicleStatus.ACTIVE
                || vehicle.getVendor().getApprovalStatus() != ApprovalStatus.APPROVED
                || !pickupPoint.isActive()) {
            throw ApiException.conflict("Vehicle is not available for booking");
        }

        boolean conflict = bookingRepository.existsConflict(vehicle.getId(), pickupDate,
                returnDate.atTime(BookingPolicy.PICKUP_TIME), policy.pendingCutoff());
        if (conflict) {
            throw ApiException.conflict("Vehicle is already booked for the selected dates");
        }

        BigDecimal rateSnapshot = vehicle.getDailyRate();
        Booking booking = new Booking();
        booking.setBookingReference("BKG-" + shortId());
        booking.setCustomer(customer);
        booking.setVehicle(vehicle);
        booking.setPickupPoint(pickupPoint);   // always the vehicle's pickup point: no mismatch possible
        booking.setPickupAt(pickupAt);
        booking.setReturnDate(returnDate);
        booking.setBillableDays(days);
        booking.setDailyRateSnapshot(rateSnapshot);
        booking.setTotalAmount(policy.totalAmount(rateSnapshot, days));
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> listMine(Long userId, int page, int size) {
        Customer customer = requireCustomer(userId);
        Page<Booking> result = bookingRepository.findByCustomerId(customer.getId(), Paging.of(page, size));
        return PageResponse.of(result.map(BookingResponse::from));
    }

    @Transactional(readOnly = true)
    public BookingResponse getMine(Long userId, Long bookingId) {
        Customer customer = requireCustomer(userId);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.notFound("Booking not found");
        }
        return BookingResponse.from(booking);
    }

    /**
     * PENDING_PAYMENT: nothing was paid, so it can be cancelled at any time.
     * CONFIRMED: allowed only until 24 hours before the 10:00 AM pickup (application time zone).
     */
    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId) {
        Customer customer = requireCustomer(userId);
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw ApiException.notFound("Booking not found");
        }
        switch (booking.getStatus()) {
            case PENDING_PAYMENT -> { /* allowed */ }
            case CONFIRMED -> {
                if (!policy.canCancel(booking.getPickupAt())) {
                    throw ApiException.conflict("Cancellation is allowed only until 24 hours before pickup");
                }
            }
            default -> throw ApiException.conflict("A booking in status " + booking.getStatus() + " cannot be cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(policy.now());
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> listForVendor(Long userId, int page, int size) {
        Vendor vendor = vendorRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No vendor profile for this account"));
        return PageResponse.of(bookingRepository.findByVehicleVendorId(vendor.getId(), Paging.of(page, size))
                .map(BookingResponse::from));
    }

    /** The owning vendor marks a CONFIRMED booking COMPLETED once the return date has arrived. */
    @Transactional
    public BookingResponse complete(Long userId, Long bookingId) {
        Vendor vendor = vendorRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No vendor profile for this account"));
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (!booking.getVehicle().getVendor().getId().equals(vendor.getId())) {
            throw ApiException.notFound("Booking not found");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw ApiException.conflict("Only CONFIRMED bookings can be completed (current: " + booking.getStatus() + ")");
        }
        if (policy.today().isBefore(booking.getReturnDate())) {
            throw ApiException.conflict("A booking can be completed only on or after its return date");
        }
        booking.setStatus(BookingStatus.COMPLETED);
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> listAll(BookingStatus status, int page, int size) {
        Page<Booking> result = status == null
                ? bookingRepository.findAll(Paging.of(page, size))
                : bookingRepository.findByStatus(status, Paging.of(page, size));
        return PageResponse.of(result.map(BookingResponse::from));
    }

    /** Called by the scheduler: frees vehicles held by bookings that were never paid. */
    @Transactional
    public int expireStaleBookings() {
        int count = bookingRepository.expireStale(policy.now(), policy.pendingCutoff());
        if (count > 0) {
            log.info("Expired {} unpaid booking(s)", count);
        }
        return count;
    }

    private Customer requireCustomer(Long userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No customer profile for this account"));
    }

    private static String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
