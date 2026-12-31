package bookrecommender.utils;

import bookrecommender.DAO.DatabaseConnection;
import java.sql.*;

public class DatabaseInitializer {

    public static void addSampleBooks(){
        // adding some sample books for testing
        String[] sampleBooks = {
                "INSERT OR IGNORE INTO books(title, author) VALUES " +
                        "('The Hobbit', 'J.R.R. Tolkien')",
                "INSERT OR IGNORE INTO books (title, author) VALUES " +
                        "('Harry Potter and the Philosopher''s Stone', 'J.K. Rowling')",
                "INSERT OR IGNORE INTO books (title, author) VALUES " +
                        "('The Hunger Games', 'Suzanne Collins')"
        };

        try(Connection cnct = DatabaseConnection.getConnection()){
            for (String sql : sampleBooks){
                cnct.createStatement().execute(sql);
            }

            // adding some sample tags
            String[] sampleTags = {
                    "INSERT OR IGNORE INTO tags (name) VALUES ('Fantasy')",
                    "INSERT OR IGNORE INTO tags (name) VALUES ('Adventure')",
                    "INSERT OR IGNORE INTO tags (name) VALUES ('Young Adult')",
                    "INSERT OR IGNORE INTO tags (name) VALUES ('Dystopian')",
                    "INSERT OR IGNORE INTO tags (name) VALUES ('Magic')"

            };

            for (String sql : sampleTags){
                cnct.createStatement().execute(sql);
            }
        } catch (SQLException e){
            e.printStackTrace();
        }
    }
}
