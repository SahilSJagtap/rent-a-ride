package com.rentaride.service;

import com.rentaride.dto.LocationDtos.CityRequest;
import com.rentaride.dto.LocationDtos.CityResponse;
import com.rentaride.dto.LocationDtos.PickupPointRequest;
import com.rentaride.dto.LocationDtos.PickupPointResponse;
import com.rentaride.entity.City;
import com.rentaride.entity.PickupPoint;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.CityRepository;
import com.rentaride.repository.PickupPointRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LocationService {

    private final CityRepository cityRepository;
    private final PickupPointRepository pickupPointRepository;

    @Transactional(readOnly = true)
    public List<CityResponse> listActiveCities() {
        return cityRepository.findByActiveTrueOrderByNameAsc().stream().map(CityResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<PickupPointResponse> listPickupPoints(Long cityId) {
        City city = cityRepository.findById(cityId).orElseThrow(() -> ApiException.notFound("City not found"));
        if (!city.isActive()) {
            throw ApiException.notFound("City not found");
        }
        return pickupPointRepository.findByCityIdAndActiveTrueOrderByNameAsc(cityId).stream()
                .map(PickupPointResponse::from).toList();
    }

    @Transactional
    public CityResponse createCity(CityRequest req) {
        String name = req.name().trim();
        String state = req.state().trim();
        String country = req.country().trim();
        if (cityRepository.existsByNameIgnoreCaseAndStateIgnoreCaseAndCountryIgnoreCase(name, state, country)) {
            throw ApiException.conflict("City already exists");
        }
        City city = new City();
        city.setName(name);
        city.setState(state);
        city.setCountry(country);
        city.setActive(req.active() == null || req.active());
        return CityResponse.from(cityRepository.save(city));
    }

    @Transactional
    public CityResponse updateCity(Long id, CityRequest req) {
        City city = cityRepository.findById(id).orElseThrow(() -> ApiException.notFound("City not found"));
        city.setName(req.name().trim());
        city.setState(req.state().trim());
        city.setCountry(req.country().trim());
        if (req.active() != null) {
            city.setActive(req.active());
        }
        return CityResponse.from(city);
    }

    @Transactional
    public PickupPointResponse createPickupPoint(PickupPointRequest req) {
        City city = cityRepository.findById(req.cityId()).orElseThrow(() -> ApiException.notFound("City not found"));
        PickupPoint point = new PickupPoint();
        point.setCity(city);
        point.setName(req.name().trim());
        point.setAddress(req.address().trim());
        point.setActive(req.active() == null || req.active());
        return PickupPointResponse.from(pickupPointRepository.save(point));
    }

    @Transactional
    public PickupPointResponse updatePickupPoint(Long id, PickupPointRequest req) {
        PickupPoint point = pickupPointRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Pickup point not found"));
        City city = cityRepository.findById(req.cityId()).orElseThrow(() -> ApiException.notFound("City not found"));
        point.setCity(city);
        point.setName(req.name().trim());
        point.setAddress(req.address().trim());
        if (req.active() != null) {
            point.setActive(req.active());
        }
        return PickupPointResponse.from(point);
    }
}
