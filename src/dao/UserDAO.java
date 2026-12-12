package dao;

import database.DBConnection;
import model.User;
import java.sql.*;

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
}