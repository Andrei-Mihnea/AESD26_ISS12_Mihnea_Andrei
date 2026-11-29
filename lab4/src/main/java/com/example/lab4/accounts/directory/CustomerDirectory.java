package com.example.lab4.accounts.directory;

import com.example.lab4.accounts.model.User;
import java.util.Optional;

public interface CustomerDirectory {
    Optional<User> findCustomer(Long id);
}
