package com.example.controller;

import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * User management REST controller.
 * Provides CRUD operations for user entities.
 *
 * @author DocGen CLI
 * @version 1.0
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    /**
     * Constructor with dependency injection.
     * @param userService Service layer for user operations
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Get all users in the system.
     * @return List of all registered users
     */
    @GetMapping
    public List<User> getAllUsers() {
        return userService.findAll();
    }

    /**
     * Create a new user.
     * @param user User data to create
     * @return Created user with generated ID
     */
    @PostMapping
    public User createUser(@RequestBody User user) {
        return userService.save(user);
    }

    /**
     * Get user by ID.
     * @param id User identifier
     * @return User details or 404 if not found
     */
    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) {
        return userService.findById(id);
    }

    /**
     * Update existing user.
     * @param id User ID to update
     * @param user Updated user data
     * @return Updated user
     */
    @PutMapping("/{id}")
    public User updateUser(@PathVariable Long id, @RequestBody User user) {
        return userService.update(id, user);
    }

    /**
     * Delete user by ID.
     * @param id User ID to delete
     */
    @DeleteMapping("/{id}")
    public void deleteUser(@PathVariable Long id) {
        userService.delete(id);
    }
}
