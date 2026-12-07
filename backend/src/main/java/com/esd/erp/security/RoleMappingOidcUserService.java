package com.esd.erp.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RBAC: after Google authenticates the user, decide the role from the e-mail.
 * E-mails in app.security.admin-emails => ROLE_ADMIN, everyone else => ROLE_USER.
 */
@Service
public class RoleMappingOidcUserService extends OidcUserService {

    private final Set<String> adminEmails;

    public RoleMappingOidcUserService(@Value("${app.security.admin-emails}") String adminEmails) {
        this.adminEmails = Arrays.stream(adminEmails.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(e -> !e.isEmpty())
                .collect(Collectors.toSet());
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser googleUser = super.loadUser(userRequest);
        String email = googleUser.getEmail();
        if (email == null || !Boolean.TRUE.equals(googleUser.getEmailVerified())) {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_email"),
                    "Google account must have a verified e-mail address");
        }
        String role = resolveRole(email);
        // "email" is used as the principal name => authentication.getName() returns the e-mail
        return new DefaultOidcUser(List.of(new SimpleGrantedAuthority(role)),
                googleUser.getIdToken(), googleUser.getUserInfo(), "email");
    }

    public String resolveRole(String email) {
        return adminEmails.contains(email.toLowerCase()) ? Roles.ADMIN : Roles.USER;
    }
}
