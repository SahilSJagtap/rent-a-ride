package com.rentaride.controller;

import com.rentaride.dto.UserDtos.UpdateProfileRequest;
import com.rentaride.dto.UserDtos.UserResponse;
import com.rentaride.service.UserService;
import com.rentaride.util.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public UserResponse me() {
        return userService.getProfile(SecurityUtils.currentUserId());
    }

    @PutMapping("/me")
    public UserResponse update(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(SecurityUtils.currentUserId(), request);
    }
}
