package com.example.lab4.accounts.internal.ports;
import com.example.lab4.accounts.model.User;
import java.time.Instant;
public interface AccessTokenIssuer {
    IssuedToken issue(User user);
    record IssuedToken(String value, long expiresIn, Instant expiresAt) {}
}
