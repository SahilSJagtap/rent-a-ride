package com.rentaride.dto;

import com.rentaride.entity.City;
import com.rentaride.entity.PickupPoint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class LocationDtos {

    private LocationDtos() {
    }

    public record CityRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 100) String state,
            @NotBlank @Size(max = 100) String country,
            Boolean active) {
    }

    public record CityResponse(Long id, String name, String state, String country, boolean active) {
        public static CityResponse from(City c) {
            return new CityResponse(c.getId(), c.getName(), c.getState(), c.getCountry(), c.isActive());
        }
    }

    public record PickupPointRequest(
            @NotNull Long cityId,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 255) String address,
            Boolean active) {
    }

    public record PickupPointResponse(Long id, Long cityId, String cityName, String name, String address, boolean active) {
        public static PickupPointResponse from(PickupPoint p) {
            return new PickupPointResponse(p.getId(), p.getCity().getId(), p.getCity().getName(),
                    p.getName(), p.getAddress(), p.isActive());
        }
    }
}
