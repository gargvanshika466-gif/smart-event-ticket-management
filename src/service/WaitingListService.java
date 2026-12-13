package service;

import database.DBConnection;
import enums.BookingStatus;
import model.Booking;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class WaitingListService {

    // Marks booking as WAITLISTED in memory (actual DB insert happens in BookingService transaction)
    public synchronized void addToWaitlist(String eventCategoryKey, Booking booking) {
        booking.setStatus(BookingStatus.WAITLISTED);
    }

    // Fetch the FIRST waiting booking_id from DB in strict FIFO order (created_at, booking_id)
    public String getNextWaitlistedBookingId(Connection con, String eventId, String categoryId) throws SQLException {
        String sql = "SELECT booking_id FROM bookings " +
                "WHERE event_id = ? AND category_id = ? AND status = 'WAITLISTED' " +
                "ORDER BY created_at ASC, booking_id ASC LIMIT 1 FOR UPDATE";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, eventId);
            ps.setString(2, categoryId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("booking_id");
                }
            }
        }
        return null;
    }

    // Count how many users are currently in the waiting list in DB
    public int getWaitingCount(String eventId, String categoryId) {
        String sql = "SELECT COUNT(*) FROM bookings WHERE event_id = ? AND category_id = ? AND status = 'WAITLISTED'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);
            ps.setString(2, categoryId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error while counting waiting list: " + e.getMessage(), e);
        }
        return 0;
    }
}