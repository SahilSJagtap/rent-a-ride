package com.rentaride.service;

import com.rentaride.dto.AuthDtos.AuthResponse;
import com.rentaride.dto.AuthDtos.LoginRequest;
import com.rentaride.dto.AuthDtos.RegisterCustomerRequest;
import com.rentaride.dto.AuthDtos.RegisterVendorRequest;
import com.rentaride.dto.UserDtos.UserResponse;
import com.rentaride.entity.*;
import com.rentaride.exception.ApiException;
import com.rentaride.repository.CustomerRepository;
import com.rentaride.repository.RoleRepository;
import com.rentaride.repository.UserRepository;
import com.rentaride.repository.VendorRepository;
import com.rentaride.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CustomerRepository customerRepository;
    private final VendorRepository vendorRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    /** Public registration can only ever create CUSTOMER or VENDOR accounts. ADMIN is never assignable here. */
    @Transactional
    public AuthResponse registerCustomer(RegisterCustomerRequest req) {
        User user = createUser(req.fullName(), req.email(), req.password(), req.phone(), RoleName.CUSTOMER);
        Customer customer = new Customer();
        customer.setUser(user);
        customerRepository.save(customer);
        return buildResponse(user);
    }

    @Transactional
    public AuthResponse registerVendor(RegisterVendorRequest req) {
        User user = createUser(req.fullName(), req.email(), req.password(), req.phone(), RoleName.VENDOR);
        Vendor vendor = new Vendor();
        vendor.setUser(user);
        vendor.setBusinessName(req.businessName().trim());
        vendor.setApprovalStatus(ApprovalStatus.PENDING);
        vendorRepository.save(vendor);
        return buildResponse(user);
    }

    public AuthResponse login(LoginRequest req) {
        String email = normalize(req.email());
        // Throws BadCredentialsException / DisabledException, mapped to 401 / 403 by GlobalExceptionHandler.
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, req.password()));
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        return buildResponse(user);
    }

    private User createUser(String fullName, String email, String rawPassword, String phone, RoleName roleName) {
        String normalized = normalize(email);
        if (userRepository.existsByEmail(normalized)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role " + roleName + " is not seeded"));
        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalized);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        user.setStatus(UserStatus.ACTIVE);
        user.setRoles(new HashSet<>(Set.of(role)));
        return userRepository.save(user);
    }

    private AuthResponse buildResponse(User user) {
        List<String> roles = user.getRoles().stream().map(r -> r.getName().name()).sorted().toList();
        String token = jwtService.generateToken(user.getEmail(), roles);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), UserResponse.from(user));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
