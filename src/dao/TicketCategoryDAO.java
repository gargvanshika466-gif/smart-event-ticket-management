package dao;

import database.DBConnection;
import model.TicketCategory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TicketCategoryDAO {

    // CREATE: save a new ticket category for an event
    public void addCategory(String eventId, TicketCategory category) throws SQLException {

        String sql = "INSERT INTO ticket_categories "
                + "(category_id, event_id, name, price, total_seats, available_seats) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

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

    // READ: one category (returns null if it does not exist)
    public TicketCategory getCategory(String eventId, String categoryId) throws SQLException {

        String sql = "SELECT * FROM ticket_categories WHERE event_id = ? AND category_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);
            ps.setString(2, categoryId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    // READ: all categories of one event
    public List<TicketCategory> getCategoriesByEvent(String eventId) throws SQLException {

        List<TicketCategory> categories = new ArrayList<>();

        String sql = "SELECT * FROM ticket_categories WHERE event_id = ? ORDER BY category_id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    categories.add(mapRow(rs));
                }
            }
        }
        return categories;
    }

    // UPDATE: change name, price and seat numbers of a category
    public void updateCategory(String eventId, TicketCategory category) throws SQLException {

        String sql = "UPDATE ticket_categories "
                + "SET name = ?, price = ?, total_seats = ?, available_seats = ? "
                + "WHERE event_id = ? AND category_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, category.getName());
            ps.setDouble(2, category.getPrice());
            ps.setInt(3, category.getTotalSeats());
            ps.setInt(4, category.getAvailableSeats());
            ps.setString(5, eventId);
            ps.setString(6, category.getId());

            ps.executeUpdate();
        }
    }

    // UPDATE: set available seats to an exact number
    public void updateAvailableSeats(String eventId, String categoryId, int seats) throws SQLException {

        String sql = "UPDATE ticket_categories SET available_seats = ? "
                + "WHERE event_id = ? AND category_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, seats);
            ps.setString(2, eventId);
            ps.setString(3, categoryId);

            ps.executeUpdate();
        }
    }

    // Take ONE seat. The database itself checks "seats > 0", so two users
    // can never take the last seat. Returns true if a seat was taken.
    public boolean decreaseAvailableSeat(String eventId, String categoryId) throws SQLException {

        String sql = "UPDATE ticket_categories SET available_seats = available_seats - 1 "
                + "WHERE event_id = ? AND category_id = ? AND available_seats > 0";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);
            ps.setString(2, categoryId);

            return ps.executeUpdate() > 0;   // 1 row changed = seat taken
        }
    }

    // Give ONE seat back (never goes above total_seats). Returns true if changed.
    public boolean increaseAvailableSeat(String eventId, String categoryId) throws SQLException {

        String sql = "UPDATE ticket_categories SET available_seats = available_seats + 1 "
                + "WHERE event_id = ? AND category_id = ? AND available_seats < total_seats";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);
            ps.setString(2, categoryId);

            return ps.executeUpdate() > 0;
        }
    }

    // DELETE
    public void deleteCategory(String eventId, String categoryId) throws SQLException {

        String sql = "DELETE FROM ticket_categories WHERE event_id = ? AND category_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, eventId);
            ps.setString(2, categoryId);

            ps.executeUpdate();
        }
    }

    // Converts one database row into a TicketCategory object
    private TicketCategory mapRow(ResultSet rs) throws SQLException {
        return new TicketCategory(
                rs.getString("category_id"),
                rs.getString("name"),
                rs.getDouble("price"),
                rs.getInt("total_seats"),
                rs.getInt("available_seats")
        );
    }
}