package com.esd.erp.security;

import org.springframework.security.core.Authentication;

/**
 * The logged-in user as seen by the service layer.
 * email = Google account e-mail (the principal name, see RoleMappingOidcUserService).
 */
public record CurrentUser(String email, boolean admin) {

    public static CurrentUser from(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> Roles.ADMIN.equals(a.getAuthority()));
        return new CurrentUser(authentication.getName(), admin);
    }
}
