package com.rentaride.service;

import com.rentaride.dto.FinanceDtos.CommissionConfigResponse;
import com.rentaride.dto.PageResponse;
import com.rentaride.entity.AuditAction;
import com.rentaride.entity.CommissionConfig;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.CommissionConfigRepository;
import com.rentaride.repository.UserRepository;
import com.rentaride.util.FinanceMath;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class CommissionService {

    private final CommissionConfigRepository repository;
    private final UserRepository userRepository;
    private final FinancialAuditService audit;

    @Value("${rentaride.finance.default-commission-percent:10.00}")
    private BigDecimal defaultRatePercent;

    /** Returns the active config; creates the default one the first time it is needed. */
    @Transactional
    public CommissionConfig getOrCreateActive() {
        return repository.findFirstByActiveTrueOrderByIdDesc().orElseGet(() -> {
            CommissionConfig config = new CommissionConfig();
            config.setRatePercent(defaultRatePercent.setScale(FinanceMath.SCALE, FinanceMath.ROUNDING));
            config.setActive(true);
            CommissionConfig saved = repository.save(config);
            audit.log(AuditAction.COMMISSION_RATE_CHANGED, null, "COMMISSION_CONFIG", saved.getId(),
                    "Default commission rate initialised to " + saved.getRatePercent() + "%");
            return saved;
        });
    }

    /** Read-only lookup that never writes. */
    @Transactional(readOnly = true)
    public BigDecimal currentRatePercent() {
        return repository.findFirstByActiveTrueOrderByIdDesc()
                .map(CommissionConfig::getRatePercent)
                .orElseGet(() -> defaultRatePercent.setScale(FinanceMath.SCALE, FinanceMath.ROUNDING));
    }

    @Transactional
    public CommissionConfigResponse getActive() {
        return CommissionConfigResponse.from(getOrCreateActive());
    }

    /**
     * Adds a new active row and deactivates the old one. Existing booking_financials keep their own
     * commission_percent snapshot, so history is never recalculated.
     */
    @Transactional
    public CommissionConfigResponse updateRate(Long adminId, BigDecimal newRate) {
        BigDecimal rate = newRate.setScale(FinanceMath.SCALE, FinanceMath.ROUNDING);
        CommissionConfig current = getOrCreateActive();
        if (current.getRatePercent().compareTo(rate) == 0) {
            throw ApiException.conflict("Commission rate is already " + rate + "%");
        }
        BigDecimal previous = current.getRatePercent();
        repository.deactivateAll();

        CommissionConfig config = new CommissionConfig();
        config.setRatePercent(rate);
        config.setActive(true);
        config.setCreatedBy(userRepository.getReferenceById(adminId));
        CommissionConfig saved = repository.save(config);

        audit.log(AuditAction.COMMISSION_RATE_CHANGED, adminId, "COMMISSION_CONFIG", saved.getId(),
                "Commission rate changed from " + previous + "% to " + rate + "% (applies to future payments only)");
        return CommissionConfigResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<CommissionConfigResponse> history(int page, int size) {
        return PageResponse.of(repository.findAll(Paging.of(page, size)).map(CommissionConfigResponse::from));
    }
}
