package com.rentaride.service;

import com.rentaride.dto.PageResponse;
import com.rentaride.dto.VendorDtos.VendorResponse;
import com.rentaride.entity.ApprovalStatus;
import com.rentaride.entity.User;
import com.rentaride.entity.Vendor;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.UserRepository;
import com.rentaride.repository.VendorRepository;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VendorService {

    private final VendorRepository vendorRepository;
    private final UserRepository userRepository;
    private final BookingPolicy policy;

    @Transactional(readOnly = true)
    public VendorResponse myProfile(Long userId) {
        return VendorResponse.from(requireVendor(userId));
    }

    @Transactional(readOnly = true)
    public PageResponse<VendorResponse> list(ApprovalStatus status, int page, int size) {
        Page<Vendor> result = status == null
                ? vendorRepository.findAll(Paging.of(page, size))
                : vendorRepository.findByApprovalStatus(status, Paging.of(page, size));
        return PageResponse.of(result.map(VendorResponse::from));
    }

    @Transactional
    public VendorResponse approve(Long vendorId, Long adminUserId) {
        return review(vendorId, adminUserId, ApprovalStatus.APPROVED);
    }

    @Transactional
    public VendorResponse reject(Long vendorId, Long adminUserId) {
        return review(vendorId, adminUserId, ApprovalStatus.REJECTED);
    }

    /** Used by VehicleService: only APPROVED vendors may list or change vehicles. */
    @Transactional(readOnly = true)
    public Vendor requireApprovedVendor(Long userId) {
        Vendor vendor = requireVendor(userId);
        if (vendor.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw ApiException.forbidden("Your vendor account is " + vendor.getApprovalStatus()
                    + ". Only approved vendors can manage vehicles");
        }
        return vendor;
    }

    public Vendor requireVendor(Long userId) {
        return vendorRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No vendor profile for this account"));
    }

    private VendorResponse review(Long vendorId, Long adminUserId, ApprovalStatus target) {
        Vendor vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> ApiException.notFound("Vendor not found"));
        if (vendor.getApprovalStatus() == target) {
            throw ApiException.conflict("Vendor is already " + target);
        }
        User admin = userRepository.getReferenceById(adminUserId);
        vendor.setApprovalStatus(target);
        vendor.setReviewedBy(admin);
        vendor.setReviewedAt(policy.now());
        return VendorResponse.from(vendor);
    }
}
