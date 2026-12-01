package com.rentaride.service;

import com.rentaride.dto.FinanceDtos.AuditLogResponse;
import com.rentaride.dto.PageResponse;
import com.rentaride.entity.AuditAction;
import com.rentaride.entity.FinancialAuditLog;
import com.rentaride.repository.FinancialAuditLogRepository;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Append-only. Joins the caller's transaction, so an audit row exists if and only if the action committed. */
@Service
@RequiredArgsConstructor
public class FinancialAuditService {

    private final FinancialAuditLogRepository repository;

    @Transactional
    public void log(AuditAction action, Long actorUserId, String entityType, Long entityId, String details) {
        FinancialAuditLog entry = new FinancialAuditLog();
        entry.setAction(action);
        entry.setActorUserId(actorUserId);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details == null ? null : (details.length() > 500 ? details.substring(0, 500) : details));
        repository.save(entry);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> list(int page, int size) {
        return PageResponse.of(repository.findAll(Paging.of(page, size)).map(AuditLogResponse::from));
    }
}
