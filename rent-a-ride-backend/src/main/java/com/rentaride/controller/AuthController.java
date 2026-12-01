package com.rentaride.controller;

import com.rentaride.dto.AuthDtos.AuthResponse;
import com.rentaride.dto.AuthDtos.LoginRequest;
import com.rentaride.dto.AuthDtos.RegisterCustomerRequest;
import com.rentaride.dto.AuthDtos.RegisterVendorRequest;
import com.rentaride.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register/customer")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerCustomer(@Valid @RequestBody RegisterCustomerRequest request) {
        return authService.registerCustomer(request);
    }

    @PostMapping("/register/vendor")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerVendor(@Valid @RequestBody RegisterVendorRequest request) {
        return authService.registerVendor(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
