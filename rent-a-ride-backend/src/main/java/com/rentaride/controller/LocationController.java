package com.rentaride.controller;

import com.rentaride.dto.LocationDtos.CityResponse;
import com.rentaride.dto.LocationDtos.PickupPointResponse;
import com.rentaride.service.LocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;

    @GetMapping
    public List<CityResponse> cities() {
        return locationService.listActiveCities();
    }

    @GetMapping("/{cityId}/pickup-points")
    public List<PickupPointResponse> pickupPoints(@PathVariable Long cityId) {
        return locationService.listPickupPoints(cityId);
    }
}
