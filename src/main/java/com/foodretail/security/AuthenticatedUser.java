package com.foodretail.security;

public record AuthenticatedUser(Long userId, String email, String role) {}
