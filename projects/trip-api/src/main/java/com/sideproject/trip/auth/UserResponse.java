package com.sideproject.trip.auth;

public record UserResponse(Long id, String email, String name, String picture) {

    public static UserResponse from(AppUser u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getName(), u.getPicture());
    }
}
