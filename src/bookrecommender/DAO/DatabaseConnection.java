package bookrecommender.DAO;

import java.sql.*;
public class DatabaseConnection {
    private static final String DB_NAME = "book_recommender.db";
    private static final String URL = "jdbc:sqlite:" + DB_NAME;
    private static Connection connection;

    public static Connection getConnection() throws SQLException {
        // checks if there is a connection that is still open
        if (connection == null || connection.isClosed()){
            try{
                // if not, create a new connection
                connection = DriverManager.getConnection(URL);
                // enabling foreign keys
                connection.createStatement().execute("PRAGMA foreign_keys = ON");
                //connection.createStatement().execute("PRAGMA journal_mode = WAL");

            } catch (SQLException e){
                System.err.println("Failed to connect to database: " + e.getMessage());
                throw e;
            }
        }
        return connection;
    }


    public static void initializeDatabase(){
        try(Connection cnct = getConnection()){
            // creating the tables
            String[] createTables = {
                    // Users table
                    "CREATE TABLE IF NOT EXISTS users (" +
                            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "  username TEXT UNIQUE NOT NULL," +
                            "  name TEXT NOT NULL," +
                            "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                            ")",

                    // Books table
                    "CREATE TABLE IF NOT EXISTS books (" +
                            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "  title TEXT NOT NULL," +
                            "  author TEXT," +
                            "  open_library_id TEXT UNIQUE," +
                            "  cover_url TEXT," +
                            "  added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                            ")",

                    // Tags table
                    "CREATE TABLE IF NOT EXISTS tags (" +
                            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "  name TEXT UNIQUE NOT NULL" +
                            ")",

                    // Book-Tag junction table
                    "CREATE TABLE IF NOT EXISTS book_tags (" +
                            "  book_id INTEGER," +
                            "  tag_id INTEGER," +
                            "  FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE," +
                            "  FOREIGN KEY (tag_id) REFERENCES tags(id) ON DELETE CASCADE," +
                            "  PRIMARY KEY (book_id, tag_id)" +
                            ")",

                    // Ratings table
                    "CREATE TABLE IF NOT EXISTS ratings (" +
                            "  user_id INTEGER," +
                            "  book_id INTEGER," +
                            "  rating INTEGER CHECK (rating >= 1 AND rating <= 5)," +
                            "  rated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                            "  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                            "  FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE," +
                            "  PRIMARY KEY (user_id, book_id)" +
                            ")",

                    // Saved recommendations table
                    "CREATE TABLE IF NOT EXISTS saved_recommendations (" +
                            "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                            "  user_id INTEGER," +
                            "  book_id INTEGER," +
                            "  recommendation_score REAL," +
                            "  saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                            "  folder_name TEXT," +
                            "  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                            "  FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE" +
                            ")",

                    "CREATE TABLE IF NOT EXISTS user_books (" +
                            "  user_id INTEGER," +
                            "  book_id INTEGER," +
                            "  added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                            "  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                            "  FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE," +
                            "  PRIMARY KEY (user_id, book_id)" +
                            ")"

            };

            for (String sql : createTables){
                cnct.createStatement().execute(sql);
            }

            // Inserting a default user (my client)
            String insertUser = "INSERT OR IGNORE INTO users (username, name) VALUES ('student' , 'Ms. A')";
            cnct.createStatement().execute(insertUser);

            System.out.println("Database initialized succesfully!");

        } catch(SQLException e){
            System.err.println("Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void closeConnection(){
        if (connection != null){
            try{
                connection.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

}
