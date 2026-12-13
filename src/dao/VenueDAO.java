package dao;

import database.DBConnection;
import model.Venue;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VenueDAO {

    public void addVenue(Venue venue) throws SQLException {

        String sql = "INSERT INTO venues (name, city, capacity) VALUES (?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, venue.getName());
            ps.setString(2, venue.getCity());
            ps.setInt(3, venue.getCapacity());

            ps.executeUpdate();
        }
    }

    public Venue getVenueById(int id) throws SQLException {

        String sql = "SELECT * FROM venues WHERE venue_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new Venue(
                            rs.getInt("venue_id"),
                            rs.getString("name"),
                            rs.getString("city"),
                            rs.getInt("capacity")
                    );
                }
            }
        }

        return null;
    }

    public List<Venue> getAllVenues() throws SQLException {

        List<Venue> venues = new ArrayList<>();

        String sql = "SELECT * FROM venues";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Venue venue = new Venue(
                        rs.getInt("venue_id"),
                        rs.getString("name"),
                        rs.getString("city"),
                        rs.getInt("capacity")
                );

                venues.add(venue);
            }
        }

        return venues;
    }

    public void updateVenue(Venue venue) throws SQLException {

        String sql = "UPDATE venues SET name = ?, city = ?, capacity = ? WHERE venue_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, venue.getName());
            ps.setString(2, venue.getCity());
            ps.setInt(3, venue.getCapacity());
            ps.setInt(4, venue.getId());

            ps.executeUpdate();
        }
    }

    public void deleteVenue(int id) throws SQLException {

        String sql = "DELETE FROM venues WHERE venue_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            ps.executeUpdate();
        }
    }
}