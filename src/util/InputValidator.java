package util;

import exception.InvalidInputException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class InputValidator {

    public static void validateEmail(String email) throws InvalidInputException {
        if (email == null || email.trim().isEmpty()) {
            throw new InvalidInputException("Email cannot be empty");
        }
        int at = email.indexOf('@');
        int dot = email.lastIndexOf('.');
        if (at <= 0) {
            throw new InvalidInputException("Email must have text before '@'");
        }
        if (dot < at + 2) {
            throw new InvalidInputException("Email must have a domain with '.' after '@'");
        }
        if (dot == email.length() - 1) {
            throw new InvalidInputException("Email cannot end with '.'");
        }
    }

    public static void validateTicketPrice(double price) throws InvalidInputException {
        if (price <= 0) {
            throw new InvalidInputException("Ticket price must be greater than 0");
        }
    }

    public static void validateSeatCount(int seats) throws InvalidInputException {
        if (seats <= 0) {
            throw new InvalidInputException("Seat count must be greater than 0");
        }
    }

    // Text field must not be null or empty
    public static void validateNotEmpty(String value, String fieldName) throws InvalidInputException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidInputException(fieldName + " cannot be empty");
        }
    }

    // Text must not be longer than the database column allows
    public static void validateMaxLength(String value, String fieldName, int max) throws InvalidInputException {
        if (value != null && value.trim().length() > max) {
            throw new InvalidInputException(fieldName + " cannot be longer than " + max + " characters");
        }
    }

    // IDs: only letters, digits, '-' and '_' (no spaces), up to 50 characters
    public static void validateId(String id, String fieldName) throws InvalidInputException {
        validateNotEmpty(id, fieldName);
        validateMaxLength(id, fieldName, 50);
        if (!id.trim().matches("[A-Za-z0-9_-]+")) {
            throw new InvalidInputException(
                    fieldName + " can contain only letters, digits, '-' and '_' (no spaces)");
        }
    }

    // Date must be YYYY-MM-DD and not in the past
    public static void validateDate(String date) throws InvalidInputException {
        validateNotEmpty(date, "Event date");
        try {
            LocalDate parsed = LocalDate.parse(date.trim());
            if (parsed.isBefore(LocalDate.now())) {
                throw new InvalidInputException("Event date cannot be in the past");
            }
        } catch (DateTimeParseException e) {
            throw new InvalidInputException(
                    "Date must be in YYYY-MM-DD format (example: 2026-12-25)");
        }
    }

    public static void validateCapacity(int capacity) throws InvalidInputException {
        if (capacity <= 0) {
            throw new InvalidInputException("Capacity must be greater than 0");
        }
    }
}
