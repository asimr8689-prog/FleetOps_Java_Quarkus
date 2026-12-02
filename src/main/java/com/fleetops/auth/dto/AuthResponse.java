package com.fleetops.auth.dto;

public record AuthResponse(String accessToken, String refreshToken, UserSummary user) {
}
