package com.rentaride.dto;

import com.rentaride.entity.Vehicle;
import com.rentaride.entity.VehicleCategory;
import com.rentaride.entity.VehicleStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class VehicleDtos {

    private VehicleDtos() {
    }

    public record VehicleRequest(
            @NotNull Long pickupPointId,
            @NotBlank @Size(max = 30) String registrationNumber,
            @NotBlank @Size(max = 80) String brand,
            @NotBlank @Size(max = 100) String model,
            @NotNull VehicleCategory category,
            @NotNull @DecimalMin(value = "0.01", message = "must be greater than 0")
            @Digits(integer = 8, fraction = 2) BigDecimal dailyRate,
            VehicleStatus status,
            @Size(max = 500) String imageUrl,
            @Size(max = 1000) String description) {
    }

    public record VehicleResponse(Long id, Long vendorId, String vendorName,
                                  Long pickupPointId, String pickupPointName, String pickupAddress,
                                  Long cityId, String cityName,
                                  String registrationNumber, String brand, String model,
                                  VehicleCategory category, BigDecimal dailyRate, VehicleStatus status,
                                  String imageUrl, String description, LocalDateTime createdAt) {
        public static VehicleResponse from(Vehicle v) {
            return new VehicleResponse(v.getId(), v.getVendor().getId(), v.getVendor().getBusinessName(),
                    v.getPickupPoint().getId(), v.getPickupPoint().getName(), v.getPickupPoint().getAddress(),
                    v.getPickupPoint().getCity().getId(), v.getPickupPoint().getCity().getName(),
                    v.getRegistrationNumber(), v.getBrand(), v.getModel(), v.getCategory(), v.getDailyRate(),
                    v.getStatus(), v.getImageUrl(), v.getDescription(), v.getCreatedAt());
        }
    }
}
