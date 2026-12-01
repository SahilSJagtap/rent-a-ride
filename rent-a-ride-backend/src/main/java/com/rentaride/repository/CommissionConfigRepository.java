package com.rentaride.repository;

import com.rentaride.entity.CommissionConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CommissionConfigRepository extends JpaRepository<CommissionConfig, Long> {

    Optional<CommissionConfig> findFirstByActiveTrueOrderByIdDesc();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update CommissionConfig c set c.active = false where c.active = true")
    int deactivateAll();
}
