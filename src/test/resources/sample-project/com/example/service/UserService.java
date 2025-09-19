package com.example.service;

import com.example.model.User;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * User business logic service.
 * Handles all user-related operations and business rules.
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Find all users in the system.
     * @return List of all users
     */
    public List<User> findAll() {
        return userRepository.findAll();
    }

    /**
     * Find user by ID.
     * @param id User identifier
     * @return User entity or null if not found
     */
    public User findById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    /**
     * Create or update a user.
     * @param user User entity to save
     * @return Saved user with generated/updated fields
     */
    public User save(User user) {
        validateUser(user);
        return userRepository.save(user);
    }

    /**
     * Update existing user.
     * @param id User ID to update
     * @param user Updated user data
     * @return Updated user
     */
    public User update(Long id, User user) {
        user.setId(id);
        return save(user);
    }

    /**
     * Delete user by ID.
     * @param id User identifier to delete
     */
    public void delete(Long id) {
        userRepository.deleteById(id);
    }

    /**
     * Validate user data before saving.
     * @param user User to validate
     * @throws IllegalArgumentException if validation fails
     */
    private void validateUser(User user) {
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }

        if (user.getName() == null || user.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
    }
}
