
package service;

import dao.UserDAO;
import exception.InvalidInputException;
import model.User;
import util.InputValidator;

import java.sql.SQLException;
import java.util.List;

public class UserService {

    private final UserDAO userDAO = new UserDAO();

    // Register a new user in MySQL
    public void registerUser(User user) throws InvalidInputException {

        if (user == null) {
            throw new InvalidInputException("User cannot be null");
        }

        if (user.getId() == null || user.getId().trim().isEmpty()) {
            throw new InvalidInputException("User ID cannot be empty");
        }

        if (user.getName() == null || user.getName().trim().isEmpty()) {
            throw new InvalidInputException("User name cannot be empty");
        }

        if (user.getRole() == null) {
            throw new InvalidInputException("User role cannot be empty");
        }

        InputValidator.validateEmail(user.getEmail());

        try {
            if (userDAO.getUserById(user.getId()) != null) {
                throw new InvalidInputException(
                        "User ID already exists: " + user.getId()
                );
            }

            userDAO.addUser(user);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while registering user", e
            );
        }
    }

    // Get user using ID
    public User getUserById(String userId) throws InvalidInputException {

        try {
            User user = userDAO.getUserById(userId);

            if (user == null) {
                throw new InvalidInputException("User not found: " + userId);
            }

            return user;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while fetching user", e
            );
        }
    }

    // Get all users from MySQL
    public List<User> getAllUsers() {

        try {
            return userDAO.getAllUsers();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while fetching users", e
            );
        }
    }

    // Update existing user
    public void updateUser(User user) throws InvalidInputException {

        if (user == null) {
            throw new InvalidInputException("User cannot be null");
        }

        getUserById(user.getId());

        InputValidator.validateEmail(user.getEmail());

        try {
            userDAO.updateUser(user);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while updating user", e
            );
        }
    }

    // Delete user
    public void deleteUser(String userId) throws InvalidInputException {

        getUserById(userId);

        try {
            userDAO.deleteUser(userId);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while deleting user", e
            );
        }
    }
}
