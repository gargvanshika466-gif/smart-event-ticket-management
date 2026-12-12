package dao;

import database.DBConnection;
import model.User;
import java.sql.*;
import model.Admin;
import model.Organizer;
import model.Attendee;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    public void addUser(User user) throws SQLException {

        String sql = "INSERT INTO users (user_id, name, email, role) VALUES (?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, user.getId());
            ps.setString(2, user.getName());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getRole().name());

            ps.executeUpdate();
        }
    }

    public User getUserById(String id) throws SQLException {
        String sql = "SELECT * FROM users WHERE user_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                String userId = rs.getString("user_id");
                String name = rs.getString("name");
                String email = rs.getString("email");
                String role = rs.getString("role");

                if (role.equals("ATTENDEE")) {
                    return new Attendee(userId, name, email);
                }
                else if (role.equals("ADMIN")) {
                    return new Admin(userId, name, email);
                }
                else if (role.equals("ORGANIZER")) {
                    return new Organizer(userId, name, email);
                }
            }
        }
        return null;
    }

    public List<User> getAllUsers() throws SQLException {
        List<User> users = new ArrayList<>();

        String sql = "SELECT * FROM users";

        try(Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql)){

            ResultSet rs = ps.executeQuery();
            while(rs.next()) {
                String userId = rs.getString("user_id");
                String name = rs.getString("name");
                String email = rs.getString("email");
                String role = rs.getString("role");

                if (role.equals("ATTENDEE")) {
                    users.add(new Attendee(userId, name, email));
                } else if (role.equals("ADMIN")) {
                    users.add(new Admin(userId, name, email));
                } else if (role.equals("ORGANIZER")) {
                    users.add(new Organizer(userId, name, email));
                }
            }
        }
        return users;
    }

    public void updateUser(User user) throws SQLException {

        String sql = "UPDATE users SET name = ?, email = ? WHERE user_id = ?";

        try( Connection con =  DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)){

            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getId());

            ps.executeUpdate();
        }
    }

    public void deleteUser(String id) throws SQLException {

        String sql = "DELETE FROM users WHERE user_id = ?";

        try( Connection con =  DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)){
             ps.setString(1, id);
             ps.executeUpdate();
        }
    }
}