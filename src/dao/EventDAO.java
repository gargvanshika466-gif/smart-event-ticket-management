package dao;

import database.DBConnection;
import enums.EventStatus;
import model.Event;
import model.TicketCategory;
import model.Venue;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EventDAO {

    private final VenueDAO venueDAO = new VenueDAO();

    // 1. Add a new Event (and its ticket categories if present)
    public void addEvent(Event event) throws SQLException {
        String sql = "INSERT INTO events (event_id, title, venue_id, event_date, status) VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, event.getId());
            ps.setString(2, event.getTitle());
            ps.setInt(3, event.getVenue().getId());
            ps.setDate(4, Date.valueOf(event.getDate())); // Expects YYYY-MM-DD format
            ps.setString(5, event.getStatus().name());

            ps.executeUpdate();
        }

        // Insert ticket categories if any were passed with the event
        if (event.getTicketCategories() != null) {
            for (TicketCategory category : event.getTicketCategories()) {
                addTicketCategory(event.getId(), category);
            }
        }
    }

    // 2. Add a TicketCategory to an existing Event
    public void addTicketCategory(String eventId, TicketCategory category) throws SQLException {
        String sql = "INSERT INTO ticket_categories (category_id, event_id, name, price, total_seats, available_seats) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, category.getId());
            ps.setString(2, eventId);
            ps.setString(3, category.getName());
            ps.setDouble(4, category.getPrice());
            ps.setInt(5, category.getTotalSeats());
            ps.setInt(6, category.getAvailableSeats());

            ps.executeUpdate();
        }
    }

    // 3. Get Event by ID (with Venue and TicketCategories loaded)
    public Event getEventById(String eventId) throws SQLException {
        String sql = "SELECT * FROM events WHERE event_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToEvent(rs);
                }
            }
        }
        return null;
    }

    // 4. Get All Events
    public List<Event> getAllEvents() throws SQLException {
        List<Event> events = new ArrayList<>();
        String sql = "SELECT * FROM events";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                events.add(mapResultSetToEvent(rs));
            }
        }
        return events;
    }

    // 5. Update Event details
    public void updateEvent(Event event) throws SQLException {
        String sql = "UPDATE events SET title = ?, venue_id = ?, event_date = ?, status = ? WHERE event_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, event.getTitle());
            ps.setInt(2, event.getVenue().getId());
            ps.setDate(3, Date.valueOf(event.getDate()));
            ps.setString(4, event.getStatus().name());
            ps.setString(5, event.getId());

            ps.executeUpdate();
        }
    }

    // 6. Update Available Seats for a TicketCategory (helpful during booking/cancellation)
    public void updateAvailableSeats(String eventId, String categoryId, int availableSeats) throws SQLException {
        String sql = "UPDATE ticket_categories SET available_seats = ? WHERE event_id = ? AND category_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, availableSeats);
            ps.setString(2, eventId);
            ps.setString(3, categoryId);

            ps.executeUpdate();
        }
    }

    // 7. Delete Event (deletes child ticket_categories first due to foreign key)
    public void deleteEvent(String eventId) throws SQLException {
        String deleteCategoriesSql = "DELETE FROM ticket_categories WHERE event_id = ?";
        String deleteEventSql = "DELETE FROM events WHERE event_id = ?";

        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement psCat = con.prepareStatement(deleteCategoriesSql)) {
                psCat.setString(1, eventId);
                psCat.executeUpdate();
            }

            try (PreparedStatement psEvent = con.prepareStatement(deleteEventSql)) {
                psEvent.setString(1, eventId);
                psEvent.executeUpdate();
            }
        }
    }

    // Helper: Fetch all TicketCategories for a given event_id
    public List<TicketCategory> getCategoriesByEventId(String eventId) throws SQLException {
        List<TicketCategory> categories = new ArrayList<>();
        String sql = "SELECT * FROM ticket_categories WHERE event_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TicketCategory category = new TicketCategory(
                            rs.getString("category_id"),
                            rs.getString("name"),
                            rs.getDouble("price"),
                            rs.getInt("total_seats"),
                            rs.getInt("available_seats")
                    );
                    categories.add(category);
                }
            }
        }
        return categories;
    }

    // Helper: Convert ResultSet row into Event object
    private Event mapResultSetToEvent(ResultSet rs) throws SQLException {
        String eventId = rs.getString("event_id");
        String title = rs.getString("title");
        int venueId = rs.getInt("venue_id");
        String date = rs.getDate("event_date").toString();
        EventStatus status = EventStatus.valueOf(rs.getString("status"));

        Venue venue = venueDAO.getVenueById(venueId);
        List<TicketCategory> categories = getCategoriesByEventId(eventId);

        return new Event(eventId, title, venue, date, status, categories);
    }
}