package com.fleetops.security;

import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;

/** Thin wrapper around BCrypt hashing so the rest of the codebase never imports Elytron directly. */
@ApplicationScoped
public class PasswordService {

    private static final int COST = 10;

    public String hash(String plainTextPassword) {
        return BcryptUtil.bcryptHash(plainTextPassword, COST);
    }

    public boolean matches(String plainTextPassword, String hash) {
        return BcryptUtil.matches(plainTextPassword, hash);
    }
}
