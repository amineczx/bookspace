package ma.amine.bookspace.auth;

import ma.amine.bookspace.user.UserResponse;

public record AuthResponse(String token, UserResponse user) {
}
