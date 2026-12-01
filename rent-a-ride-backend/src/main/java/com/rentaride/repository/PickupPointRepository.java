package com.rentaride.repository;

import com.rentaride.entity.PickupPoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PickupPointRepository extends JpaRepository<PickupPoint, Long> {
    List<PickupPoint> findByCityIdAndActiveTrueOrderByNameAsc(Long cityId);
}
