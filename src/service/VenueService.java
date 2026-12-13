package service;

import dao.VenueDAO;
import exception.InvalidInputException;
import model.Venue;
import util.InputValidator;

import java.sql.SQLException;

public class VenueService {

    private final VenueDAO venueDAO = new VenueDAO();

    // Returns a Venue that exists in the database (with its database id).
    // If the same venue (name + city + capacity) is already saved, it is reused.
    public Venue getOrCreateVenue(String name, String city, int capacity)
            throws InvalidInputException {

        InputValidator.validateNotEmpty(name, "Venue name");
        InputValidator.validateMaxLength(name, "Venue name", 100);
        InputValidator.validateNotEmpty(city, "Venue city");
        InputValidator.validateMaxLength(city, "Venue city", 100);
        InputValidator.validateCapacity(capacity);

        String cleanName = name.trim();
        String cleanCity = city.trim();

        try {
            Venue found = findVenue(cleanName, cleanCity, capacity);

            if (found == null) {
                venueDAO.addVenue(new Venue(cleanName, cleanCity, capacity));
                found = findVenue(cleanName, cleanCity, capacity);
            }

            if (found == null) {
                throw new RuntimeException("Venue was saved but could not be read back");
            }
            return found;

        } catch (SQLException e) {
            throw new RuntimeException("Database error while saving venue", e);
        }
    }

    // looks through saved venues; returns the newest one that matches, or null
    private Venue findVenue(String name, String city, int capacity) throws SQLException {

        Venue newest = null;

        for (Venue venue : venueDAO.getAllVenues()) {
            if (venue.getName().equals(name)
                    && venue.getCity().equals(city)
                    && venue.getCapacity() == capacity) {

                if (newest == null || venue.getId() > newest.getId()) {
                    newest = venue;
                }
            }
        }
        return newest;
    }
}