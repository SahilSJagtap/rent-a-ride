package com.rentaride.dto;

import com.rentaride.entity.ApprovalStatus;
import com.rentaride.entity.Vendor;

import java.time.LocalDateTime;

public final class VendorDtos {

    private VendorDtos() {
    }

    public record VendorResponse(Long id, Long userId, String fullName, String email, String businessName,
                                 ApprovalStatus approvalStatus, LocalDateTime reviewedAt, LocalDateTime createdAt) {
        public static VendorResponse from(Vendor v) {
            return new VendorResponse(v.getId(), v.getUser().getId(), v.getUser().getFullName(),
                    v.getUser().getEmail(), v.getBusinessName(), v.getApprovalStatus(),
                    v.getReviewedAt(), v.getCreatedAt());
        }
    }
}
