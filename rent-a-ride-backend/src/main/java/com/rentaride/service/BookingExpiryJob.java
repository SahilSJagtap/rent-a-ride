package com.rentaride.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BookingExpiryJob {

    private final BookingService bookingService;

    @Scheduled(fixedDelayString = "${rentaride.booking.expiry-sweep-ms}")
    public void sweep() {
        bookingService.expireStaleBookings();
    }
}
