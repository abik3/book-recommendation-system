package bookrecommender.DAO;

import bookrecommender.model.User;
import java.sql.*;

public class UserDAO {

    public User getUserByUsername(String username) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "SELECT * FROM users WHERE username = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setName(rs.getString("name"));
                return user;
            }
        }
        return null;
    }

    public User getDefaultUser() throws SQLException {
        return getUserByUsername("student");
    }

    public int createUser(String username, String name) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "INSERT INTO users (username, name) VALUES (?, ?)";

        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, username);
            pstmt.setString(2, name);
            pstmt.executeUpdate();

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return -1;
    }
}