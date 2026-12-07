package com.esd.erp.dto;

/** Returned by GET /api/auth/me so the React app knows who is logged in. */
public record CurrentUserResponse(boolean authenticated, String email, String name, String picture, String role) {
    public static CurrentUserResponse anonymous() {
        return new CurrentUserResponse(false, null, null, null, null);
    }
}
