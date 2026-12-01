package com.rentaride.repository;

import com.rentaride.entity.FinancialAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinancialAuditLogRepository extends JpaRepository<FinancialAuditLog, Long> {
}
