package com.rentaride.dto;

import com.rentaride.entity.User;
import com.rentaride.entity.UserStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserResponse(Long id, String fullName, String email, String phone,
                               UserStatus status, Set<String> roles, LocalDateTime createdAt) {
        public static UserResponse from(User u) {
            Set<String> roles = u.getRoles().stream()
                    .map(r -> r.getName().name())
                    .collect(Collectors.toCollection(TreeSet::new));
            return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                    u.getStatus(), roles, u.getCreatedAt());
        }
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String fullName,
            @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "must be a valid phone number") String phone) {
    }
}
