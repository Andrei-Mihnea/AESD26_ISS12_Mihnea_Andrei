package com.example.lab4.application.dto;

import com.example.lab4.accounts.model.Role;

public record RegistrationResponse(Long id, String username, Role role) {
}
