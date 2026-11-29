package com.example.lab4.accounts.internal;

import com.example.lab4.accounts.directory.CustomerDirectory;
import com.example.lab4.accounts.internal.ports.UserRepository;
import com.example.lab4.accounts.model.Role;
import com.example.lab4.accounts.model.User;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
class RepositoryCustomerDirectory implements CustomerDirectory {
    private final UserRepository users;

    RepositoryCustomerDirectory(UserRepository users) {
        this.users = users;
    }

    @Override
    public Optional<User> findCustomer(Long id) {
        return users.findByIdAndRole(id, Role.CUSTOMER);
    }
}
