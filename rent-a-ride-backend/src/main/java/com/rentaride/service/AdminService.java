package com.rentaride.service;

import com.rentaride.dto.AdminDtos.StatsResponse;
import com.rentaride.dto.PageResponse;
import com.rentaride.dto.UserDtos.UserResponse;
import com.rentaride.entity.ApprovalStatus;
import com.rentaride.entity.BookingStatus;
import com.rentaride.entity.User;
import com.rentaride.entity.UserStatus;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.*;
import com.rentaride.util.Paging;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final VendorRepository vendorRepository;
    private final VehicleRepository vehicleRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        BigDecimal revenue = paymentRepository.sumSuccessfulAmount();
        return new StatsResponse(
                userRepository.count(),
                customerRepository.count(),
                vendorRepository.count(),
                vendorRepository.countByApprovalStatus(ApprovalStatus.PENDING),
                vehicleRepository.count(),
                bookingRepository.count(),
                bookingRepository.countByStatus(BookingStatus.CONFIRMED),
                bookingRepository.countByStatus(BookingStatus.COMPLETED),
                bookingRepository.countByStatus(BookingStatus.CANCELLED),
                revenue == null ? BigDecimal.ZERO : revenue);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(int page, int size) {
        return PageResponse.of(userRepository.findAll(Paging.of(page, size)).map(UserResponse::from));
    }

    @Transactional
    public UserResponse updateUserStatus(Long adminId, Long userId, UserStatus status) {
        if (adminId.equals(userId)) {
            throw ApiException.badRequest("You cannot change your own account status");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        user.setStatus(status);
        return UserResponse.from(user);
    }
}
