package service;

import dao.EventDAO;
import exception.EventNotFoundException;
import exception.InvalidInputException;
import model.Event;
import model.TicketCategory;
import util.InputValidator;

import java.sql.SQLException;
import java.util.List;

public class EventService {
    private final EventDAO eventDAO = new EventDAO();

    public void createEvent(Event event) throws InvalidInputException {
        if (event == null) {
            throw new InvalidInputException("Event cannot be null");
        }
        if (event.getId() == null || event.getId().trim().isEmpty()) {
            throw new InvalidInputException("Event ID cannot be empty");
        }
        if (event.getVenue() == null || event.getVenue().getId() <= 0) {
            throw new InvalidInputException("Valid Venue with database ID is required");
        }
        try {
            if (eventDAO.getEventById(event.getId()) != null) {
                throw new InvalidInputException("Event ID already exists: " + event.getId());
            }
            eventDAO.addEvent(event);
        } catch (SQLException e) {
            throw new RuntimeException("Database error while creating event: " + e.getMessage(), e);
        }
    }

    public void addCategoryToEvent(String eventId, TicketCategory category)
            throws EventNotFoundException, InvalidInputException {
        if (category == null) {
            throw new InvalidInputException("Ticket category cannot be null");
        }
        InputValidator.validateTicketPrice(category.getPrice());
        InputValidator.validateSeatCount(category.getTotalSeats());

        // Ensure event exists first (throws EventNotFoundException if not)
        getEventById(eventId);

        try {
            eventDAO.addTicketCategory(eventId, category);
        } catch (SQLException e) {
            throw new RuntimeException("Database error while adding ticket category: " + e.getMessage(), e);
        }
    }

    public Event getEventById(String eventId) throws EventNotFoundException {
        try {
            Event event = eventDAO.getEventById(eventId);
            if (event == null) {
                throw new EventNotFoundException("Event not found: " + eventId);
            }
            return event;
        } catch (SQLException e) {
            throw new RuntimeException("Database error while fetching event: " + e.getMessage(), e);
        }
    }

    public List<Event> getAllEvents() {
        try {
            return eventDAO.getAllEvents();
        } catch (SQLException e) {
            throw new RuntimeException("Database error while fetching all events: " + e.getMessage(), e);
        }
    }

    public void deleteEvent(String eventId) throws EventNotFoundException {
        getEventById(eventId); // Throws EventNotFoundException if event doesn't exist
        try {
            eventDAO.deleteEvent(eventId);
        } catch (SQLException e) {
            throw new RuntimeException("Database error while deleting event: " + e.getMessage(), e);
        }
    }
}