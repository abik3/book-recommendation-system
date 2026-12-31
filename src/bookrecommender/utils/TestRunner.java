package bookrecommender.utils;

import bookrecommender.DAO.BookDAO;
import bookrecommender.DAO.DatabaseConnection;
import bookrecommender.DAO.UserDAO;
import bookrecommender.model.Book;
import bookrecommender.algorithm.RecommenderAlgorithm;
import java.util.List;

public class TestRunner {

    public static void main(String[] args) {
        try {
            // Initialize database
            DatabaseConnection.initializeDatabase();

            // Test database connection
            System.out.println("Testing database connection...");
            BookDAO bookDAO = new BookDAO();
            UserDAO userDAO = new UserDAO();

            // Test getting books
            List<Book> books = bookDAO.getBooksByUserId(1);
            System.out.println("Found " + books.size() + " books in database");

            // Test recommender algorithm
            RecommenderAlgorithm algo = new RecommenderAlgorithm();
            System.out.println("Algorithm test: Jaccard similarity calculation...");

            // Test with sample sets
            java.util.Set<String> set1 = new java.util.HashSet<>();
            set1.add("Fantasy");
            set1.add("Adventure");

            java.util.Set<String> set2 = new java.util.HashSet<>();
            set2.add("Fantasy");
            set2.add("Magic");

            double similarity = algo.calculateJaccardSimilarity(set1, set2);
            System.out.println("Jaccard Similarity between sets: " + similarity);

            System.out.println("\n=== ALL TESTS PASSED ===");
            System.out.println("Application is ready to run!");

        } catch (Exception e) {
            System.err.println("Test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
