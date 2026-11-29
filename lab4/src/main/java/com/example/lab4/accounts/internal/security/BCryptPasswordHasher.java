package com.example.lab4.accounts.internal.security;

import com.example.lab4.accounts.internal.ports.PasswordHasher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BCryptPasswordHasher implements PasswordHasher {
    private final PasswordEncoder encoder;
    public BCryptPasswordHasher(PasswordEncoder encoder) { this.encoder = encoder; }
    @Override public String encode(String rawPassword) { return encoder.encode(rawPassword); }
}
