package bookrecommender.utils;

import bookrecommender.DAO.BookDAO;
import bookrecommender.model.Book;
import java.util.Arrays;

public class SampleDataPopulator {

    public static void populateSampleData() {
        try {
            BookDAO bookDAO = new BookDAO();

            // Sample books with tags
            Book[] sampleBooks = {
                    new Book("The Hobbit", "J.R.R. Tolkien",
                            Arrays.asList("Fantasy", "Adventure", "Classic")),
                    new Book("Harry Potter and the Philosopher's Stone", "J.K. Rowling",
                            Arrays.asList("Fantasy", "Magic", "Young Adult", "Adventure")),
                    new Book("The Hunger Games", "Suzanne Collins",
                            Arrays.asList("Dystopian", "Young Adult", "Adventure", "Science Fiction")),
                    new Book("To Kill a Mockingbird", "Harper Lee",
                            Arrays.asList("Classic", "Historical", "Social Issues")),
                    new Book("1984", "George Orwell",
                            Arrays.asList("Dystopian", "Political", "Classic", "Science Fiction")),
                    new Book("Pride and Prejudice", "Jane Austen",
                            Arrays.asList("Romance", "Classic", "Historical")),
                    new Book("The Great Gatsby", "F. Scott Fitzgerald",
                            Arrays.asList("Classic", "American Literature", "Tragedy")),
                    new Book("The Catcher in the Rye", "J.D. Salinger",
                            Arrays.asList("Coming of Age", "Young Adult", "Classic"))
            };

            for (Book book : sampleBooks) {
                bookDAO.addBookWithTags(book);
            }

            System.out.println("Sample data populated successfully!");

        } catch (Exception e) {
            System.err.println("Failed to populate sample data: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        populateSampleData();
    }
}