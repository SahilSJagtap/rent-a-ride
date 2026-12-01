package com.rentaride.util;

import com.rentaride.exception.ApiException;
import com.rentaride.security.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            throw ApiException.unauthorized("Not authenticated");
        }
        return details.getId();
    }
}
