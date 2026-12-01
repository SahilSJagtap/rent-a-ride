package com.rentaride.repository;

import com.rentaride.entity.City;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CityRepository extends JpaRepository<City, Long> {
    List<City> findByActiveTrueOrderByNameAsc();

    boolean existsByNameIgnoreCaseAndStateIgnoreCaseAndCountryIgnoreCase(String name, String state, String country);
}
