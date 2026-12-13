package dao;

import database.DBConnection;
import enums.BookingStatus;
import model.Booking;
import model.Event;
import model.TicketCategory;
import model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {

    // used to rebuild the User and TicketCategory objects of a booking
    private final UserDAO userDAO = new UserDAO();
    private final TicketCategoryDAO categoryDAO = new TicketCategoryDAO();

    // CREATE: save a new booking
    public void addBooking(Booking booking) throws SQLException {

        String sql = "INSERT INTO bookings "
                + "(booking_id, user_id, event_id, category_id, status, ticket_code) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, booking.getBookingId());
            ps.setString(2, booking.getUser().getId());
            ps.setString(3, booking.getEvent().getId());
            ps.setString(4, booking.getCategory().getId());
            ps.setString(5, booking.getStatus().name());
            ps.setString(6, booking.getTicketCode());   // null is saved as NULL

            ps.executeUpdate();
        }
    }

    // READ: one booking (returns null if not found)
    public Booking getBookingById(String bookingId) throws SQLException {

        String sql = "SELECT * FROM bookings WHERE booking_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    // READ: all bookings of one user
    public List<Booking> getBookingsByUser(String userId) throws SQLException {

        List<Booking> bookings = new ArrayList<>();

        String sql = "SELECT * FROM bookings WHERE user_id = ? ORDER BY created_at, booking_id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bookings.add(mapRow(rs));
                }
            }
        }
        return bookings;
    }

    // READ: waiting list of one category, oldest first (first in, first out)
    public List<Booking> getWaitlist(String eventId, String categoryId) throws SQLException {

        List<Booking> waitlist = new ArrayList<>();

        String sql = "SELECT * FROM bookings "
                + "WHERE event_id = ? AND category_id = ? AND status = 'WAITLISTED' "
                + "ORDER BY created_at, booking_id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);
            ps.setString(2, categoryId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    waitlist.add(mapRow(rs));
                }
            }
        }
        return waitlist;
    }

    // UPDATE: change status and ticket code together
    // (confirm -> CONFIRMED + code, cancel -> CANCELLED + null)
    public void updateBookingStatus(String bookingId, BookingStatus status, String ticketCode)
            throws SQLException {

        String sql = "UPDATE bookings SET status = ?, ticket_code = ? WHERE booking_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status.name());
            ps.setString(2, ticketCode);
            ps.setString(3, bookingId);

            ps.executeUpdate();
        }
    }

    // Duplicate check: does this user already have a live booking for this event?
    public boolean hasActiveBooking(String userId, String eventId) throws SQLException {

        String sql = "SELECT COUNT(*) FROM bookings "
                + "WHERE user_id = ? AND event_id = ? AND status <> 'CANCELLED'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, userId);
            ps.setString(2, eventId);

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // Highest number used in ids like B1, B2, B10 (0 if there are no bookings).
    // After a restart, the next id = this number + 1, so ids never repeat.
    public int getLastBookingNumber() throws SQLException {

        String sql = "SELECT MAX(CAST(SUBSTRING(booking_id, 2) AS UNSIGNED)) FROM bookings";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            rs.next();
            return rs.getInt(1);   // NULL (no rows) becomes 0
        }
    }

    // DELETE
    public void deleteBooking(String bookingId) throws SQLException {

        String sql = "DELETE FROM bookings WHERE booking_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, bookingId);

            ps.executeUpdate();
        }
    }

    // Converts one database row into a Booking object
    private Booking mapRow(ResultSet rs) throws SQLException {

        String userId = rs.getString("user_id");
        String eventId = rs.getString("event_id");
        String categoryId = rs.getString("category_id");

        User user = userDAO.getUserById(userId);
        TicketCategory category = categoryDAO.getCategory(eventId, categoryId);

        // light Event: only the id is filled (full events come from the event DAO)
        Event event = new Event();
        event.setId(eventId);

        return new Booking(
                rs.getString("booking_id"),
                user,
                event,
                category,
                BookingStatus.valueOf(rs.getString("status")),
                rs.getString("ticket_code")
        );
    }
}