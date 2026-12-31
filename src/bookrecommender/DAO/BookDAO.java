package bookrecommender.DAO;

import bookrecommender.model.Book;
import java.sql.*;
import java.util.*;

public class BookDAO {

    public int addBook(Book book) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "INSERT INTO books (title, author, open_library_id, cover_url) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, book.getTitle());
            pstmt.setString(2, book.getAuthor());
            pstmt.setString(3, book.getOpenLibraryID());
            pstmt.setString(4, null);


            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                ResultSet rs = pstmt.getGeneratedKeys();
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return -1;
    }

    public int addTag(String tagName) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        // First, check if tag exists
        String checkSql = "SELECT id FROM tags WHERE name = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
            pstmt.setString(1, tagName);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("id");
            }
        }

        // If not exists, insert
        String insertSql = "INSERT INTO tags (name) VALUES (?)";
        try (PreparedStatement pstmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, tagName);
            pstmt.executeUpdate();
            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return -1;
    }

    public void linkBookToTag(int bookId, int tagId) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "INSERT OR IGNORE INTO book_tags (book_id, tag_id) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, bookId);
            pstmt.setInt(2, tagId);
            pstmt.executeUpdate();
        }
    }

    public void addBookWithTags(Book book) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        try { conn.setAutoCommit(false); // Start transaction

            // Add book
            int bookId = addBook(book);
            if (bookId == -1) {
                throw new SQLException("Failed to add book");
            }

            // Add tags and link them
            if (book.getTags() != null) {
                for (String tagName : book.getTags()) {
                    int tagId = addTag(tagName);
                    if (tagId != -1) {
                        linkBookToTag(bookId, tagId);
                    }
                }
            }

            conn.commit(); // Commit transaction
            book.setId(bookId);

        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Book> getBooksByUserId(int userId) throws SQLException {
        List<Book> books = new ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        String sql = "SELECT b.*, r.rating FROM books b " +
                "JOIN user_books ub ON b.id = ub.book_id " +
                "LEFT JOIN ratings r ON b.id = r.book_id AND r.user_id = ub.user_id " +
                "WHERE ub.user_id = ? " +
                "ORDER BY b.title";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Book book = new Book();
                book.setId(rs.getInt("id"));
                book.setTitle(rs.getString("title"));
                book.setAuthor(rs.getString("author"));
                book.setOpenLibraryID(rs.getString("open_library_id"));

                // Set rating if exists
                double rating = rs.getDouble("rating");
                if (!rs.wasNull()) {
                    book.setUserRating(rating);
                }

                // Get tags for this book
                book.setTags(getTagsForBook(book.getId()));

                books.add(book);
            }
        }
        return books;
    }

    public List<String> getTagsForBook(int bookId) throws SQLException {
        List<String> tags = new ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        String sql = "SELECT t.name FROM tags t " +
                "JOIN book_tags bt ON t.id = bt.tag_id " +
                "WHERE bt.book_id = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, bookId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                tags.add(rs.getString("name"));
            }
        }
        return tags;
    }

    public List<Book> getUnratedBooksForUser(int userId) throws SQLException {
        List<Book> books = new ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        String sql = "SELECT b.* FROM books b " +
                "WHERE b.id NOT IN (SELECT book_id FROM ratings WHERE user_id = ?) " +
                "ORDER BY b.title";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Book book = new Book();
                book.setId(rs.getInt("id"));
                book.setTitle(rs.getString("title"));
                book.setAuthor(rs.getString("author"));
                book.setOpenLibraryID(rs.getString("open_library_id"));
                book.setTags(getTagsForBook(book.getId()));

                books.add(book);
            }
        }
        return books;
    }

    public List<Book> searchBooksByTitle(String title) throws SQLException {
        List<Book> books = new ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        String sql = "SELECT * FROM books WHERE LOWER(title) LIKE LOWER(?) ORDER BY title";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + title + "%");
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Book book = new Book();
                book.setId(rs.getInt("id"));
                book.setTitle(rs.getString("title"));
                book.setAuthor(rs.getString("author"));
                book.setOpenLibraryID(rs.getString("open_library_id"));
                book.setTags(getTagsForBook(book.getId()));

                books.add(book);
            }
        }
        return books;
    }

    public void rateBook(int userId, int bookId, int rating) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "INSERT OR REPLACE INTO ratings (user_id, book_id, rating) VALUES (?, ?, ?)";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, bookId);
            pstmt.setInt(3, rating);
            pstmt.executeUpdate();
        }
    }

    public void saveRecommendation(int userId, int bookId, double score, String folderName) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "INSERT INTO saved_recommendations (user_id, book_id, recommendation_score, folder_name) VALUES (?, ?, ?, ?)";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, bookId);
            pstmt.setDouble(3, score);
            pstmt.setString(4, folderName);
            pstmt.executeUpdate();
        }
    }

    public List<Book> getSavedRecommendations(int userId) throws SQLException {
        List<Book> books = new ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        String sql = "SELECT b.*, sr.recommendation_score, sr.folder_name, sr.saved_at " +
                "FROM books b " +
                "JOIN saved_recommendations sr ON b.id = sr.book_id " +
                "WHERE sr.user_id = ? " +
                "ORDER BY sr.saved_at DESC";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Book book = new Book();
                book.setId(rs.getInt("id"));
                book.setTitle(rs.getString("title"));
                book.setAuthor(rs.getString("author"));
                book.setTags(getTagsForBook(book.getId()));
                // Add saved recommendation info
                book.setUserRating(rs.getDouble("recommendation_score"));
                // We'll store folder name in a custom field or create a new class
                book.setFolderName(rs.getString("folder_name"));

                books.add(book);
            }
        }
        return books;
    }

    public boolean bookExists(String openLibraryId) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "SELECT COUNT(*) as count FROM books WHERE open_library_id = ?";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, openLibraryId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("count") > 0;
            }
        }
        return false;
    }

    public List<Book> getSavedRecommendationsByFolder(int userId, String folder) throws SQLException {
        List<Book> books = new ArrayList<>();
        Connection conn = DatabaseConnection.getConnection();
        String sql = "SELECT b.*, sr.recommendation_score, sr.folder_name, sr.saved_at " +
                "FROM books b " +
                "JOIN saved_recommendations sr ON b.id = sr.book_id " +
                "WHERE sr.user_id = ? " +
                (folder.equals("All") ? "" : "AND sr.folder_name = ? ") +
                "ORDER BY sr.saved_at DESC";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            if (!folder.equals("All")) {
                pstmt.setString(2, folder);
            }
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Book book = new Book();
                book.setId(rs.getInt("id"));
                book.setTitle(rs.getString("title"));
                book.setAuthor(rs.getString("author"));
                book.setTags(getTagsForBook(book.getId()));
                book.setUserRating(rs.getDouble("recommendation_score"));
                book.setFolderName(rs.getString("folder_name"));
                books.add(book);
            }
        }
        return books;
    }

    public void addUserBook(int userId, int bookId) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "INSERT OR IGNORE INTO user_books (user_id, book_id) VALUES (?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, bookId);
            pstmt.executeUpdate();
        }
    }

    public void removeSavedRecommendation(int userId, int bookId) throws SQLException {
        Connection conn = DatabaseConnection.getConnection();
        String sql = "DELETE FROM saved_recommendations WHERE user_id = ? AND book_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, bookId);
            pstmt.executeUpdate();
        }
    }

}
