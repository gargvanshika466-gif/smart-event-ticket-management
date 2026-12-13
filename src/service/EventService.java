
package service;

import dao.EventDAO;
import exception.EventNotFoundException;
import exception.InvalidInputException;
import model.Event;
import model.TicketCategory;
import util.InputValidator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class EventService {

    private final EventDAO eventDAO = new EventDAO();

    // Create a new event
    public void createEvent(Event event) throws InvalidInputException {

        if (event == null) {
            throw new InvalidInputException("Event cannot be null");
        }

        if (event.getId() == null || event.getId().trim().isEmpty()) {
            throw new InvalidInputException("Event ID cannot be empty");
        }

        if (event.getVenue() == null || event.getVenue().getId() <= 0) {
            throw new InvalidInputException(
                    "Valid Venue with database ID is required"
            );
        }

        try {
            if (eventDAO.getEventById(event.getId()) != null) {
                throw new InvalidInputException(
                        "Event ID already exists: " + event.getId()
                );
            }

            eventDAO.addEvent(event);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while creating event", e
            );
        }
    }

    // Add ticket category to an event
    public void addCategoryToEvent(String eventId, TicketCategory category)
            throws EventNotFoundException, InvalidInputException {

        if (category == null) {
            throw new InvalidInputException(
                    "Ticket category cannot be null"
            );
        }

        InputValidator.validateTicketPrice(category.getPrice());
        InputValidator.validateSeatCount(category.getTotalSeats());

        getEventById(eventId);

        try {
            eventDAO.addTicketCategory(eventId, category);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while adding ticket category", e
            );
        }
    }

    // Get event by ID
    public Event getEventById(String eventId)
            throws EventNotFoundException {

        try {
            Event event = eventDAO.getEventById(eventId);

            if (event == null) {
                throw new EventNotFoundException(
                        "Event not found: " + eventId
                );
            }

            return event;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while fetching event", e
            );
        }
    }

    // Get all events
    public List<Event> getAllEvents() {

        try {
            return eventDAO.getAllEvents();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while fetching all events", e
            );
        }
    }

    // Delete event
    public void deleteEvent(String eventId)
            throws EventNotFoundException {

        getEventById(eventId);

        try {
            eventDAO.deleteEvent(eventId);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Database error while deleting event", e
            );
        }
    }

    // 1. Get only active events using Stream API
    public List<Event> getActiveEvents() {

        return getAllEvents()
                .stream()
                .filter(event -> event.getStatus() != null
                        && event.getStatus().name().equals("ACTIVE"))
                .collect(Collectors.toList());
    }

    // 2. Get upcoming active events
    public List<Event> getUpcomingEvents() {

        LocalDate today = LocalDate.now();

        return getAllEvents()
                .stream()
                .filter(event -> event.getStatus() != null
                        && event.getStatus().name().equals("ACTIVE"))
                .filter(event -> event.getDate() != null
                        && !LocalDate.parse(event.getDate()).isBefore(today))
                .collect(Collectors.toList());
    }

    // 3. Sort events by date (earliest first)
    public List<Event> sortEventsByDate() {

        return getAllEvents()
                .stream()
                .sorted(Comparator.comparing(
                        event -> LocalDate.parse(event.getDate())
                ))
                .collect(Collectors.toList());
    }

    // 4. Sort events by cheapest ticket price (lowest first)
    public List<Event> sortEventsByTicketPrice() {

        return getAllEvents()
                .stream()
                .sorted(Comparator.comparingDouble(event ->
                        event.getTicketCategories()
                                .stream()
                                .mapToDouble(TicketCategory::getPrice)
                                .min()
                                .orElse(Double.MAX_VALUE)
                ))
                .collect(Collectors.toList());
    }

    // 5. Search events by ID or title
    public List<Event> searchEvents(String keyword) {

        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllEvents();
        }

        String searchText = keyword.trim().toLowerCase();

        return getAllEvents()
                .stream()
                .filter(event ->
                        event.getId().toLowerCase().contains(searchText)
                                || event.getTitle().toLowerCase().contains(searchText)
                )
                .collect(Collectors.toList());
    }
}
