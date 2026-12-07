package com.esd.erp.controller;

import com.esd.erp.dto.CurrentUserResponse;
import com.esd.erp.security.CurrentUser;
import com.esd.erp.security.Roles;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the React app who is logged in and with which role. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @GetMapping("/me")
    public CurrentUserResponse me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return CurrentUserResponse.anonymous();
        }
        CurrentUser user = CurrentUser.from(authentication);
        String name = user.email();
        String picture = null;
        if (authentication.getPrincipal() instanceof OidcUser oidc) {
            name = oidc.getFullName() != null ? oidc.getFullName() : name;
            picture = oidc.getPicture();
        }
        String role = user.admin() ? Roles.ADMIN.substring(5) : Roles.USER.substring(5);
        return new CurrentUserResponse(true, user.email(), name, picture, role);
    }
}
