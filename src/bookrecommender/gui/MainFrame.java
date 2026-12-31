package bookrecommender.gui;

import bookrecommender.DAO.BookDAO;
import bookrecommender.DAO.DatabaseConnection;
import bookrecommender.DAO.UserDAO;
import bookrecommender.api.OpenLibraryClient;
import bookrecommender.algorithm.RecommenderAlgorithm;
import bookrecommender.model.Book;
import bookrecommender.model.User;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import java.awt.*;
import java.util.*;
import java.util.List;

public class MainFrame extends JFrame {

    // GUI COMPONENTS
    // JTabbed Pane allows multiple tabs in the same window
    private JTabbedPane tabbedPane;

    // JTables for displaying data in tabular format
    private JTable searchResultsTable;      // show books from API/local search
    private JTable ratedBooksTable;         // show books the user has rated
    private JTable recommendationsTable;    // show generated recommendations
    private JTable savedTable;              // show saved recommendations

    // TableModels: These control the data in the JTables
    private DefaultTableModel searchTableModel;
    private DefaultTableModel ratedTableModel;
    private DefaultTableModel recommendationsTableModel;
    private DefaultTableModel savedTableModel;

    // DAOs (Data Access Objects): Handle database operations (CRUD: Create, Read, Update, Delete)
    private BookDAO bookDAO;        // book-related database operations
    private UserDAO userDAO;        // user-related database operations

    // API Client: Communicates with external Open Library API
    private OpenLibraryClient apiClient;

    // Algorithm: Contains the recommendation logic (Jaccard Similarity)
    private RecommenderAlgorithm recommender;

    // Current logged-in user
    private User currentUser;

    // JTextField: Single-line text input field
    private JTextField searchField;

    // JComboBox: Dropdown menu for selecting options
    private JComboBox<String> folderComboBox;

    // stores the last search results
    private List<Book> currentSearchResults;

    // stores books displayed in rated books tab
    private List<Book> currentRatedBooks;

    // stores books displayed in recommendations tab
    private List<Book> currentRecommendations;

    // stores books displayed in saved recommendations tab
    private List<Book> currentSavedBooks;

    public MainFrame() {

        // initialize all DAOs and clients
        // Using try-catch to handle potential errors during initialization
        try {
            bookDAO = new BookDAO();
            userDAO = new UserDAO();
            apiClient = new OpenLibraryClient();
            recommender = new RecommenderAlgorithm();
            currentUser = userDAO.getDefaultUser();
            if (currentUser == null) {
                currentUser = new User();
                currentUser.setId(1);
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to initialize: " + e.getMessage(), "Initialization Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        // window settings
        setTitle("Book Recommendation System - For" + currentUser.getName());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);


        initializeComponents();
        loadData();
    }

    private void initializeComponents() {
        tabbedPane = new JTabbedPane();

        // Creating different tabs for the different features
        tabbedPane.addTab("🔍 Search & Add Books", createSearchPanel());
        tabbedPane.addTab("⭐ My Rated Books", createRatingsPanel());
        tabbedPane.addTab("💡 Get Recommendations", createRecommendationsPanel());
        tabbedPane.addTab("📚 My Saved Recommendations", createSavedPanel());

        add(tabbedPane, BorderLayout.CENTER);

        // adding a menu bar
        setJMenuBar(createMenuBar());
    }

    /** Builds the Search Tab panel
     * has a search bar, result table, and a button at the bottom to add the selected
     * book
     *
     */
    private JPanel createSearchPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // search bar at the top
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        searchField = new JTextField(30);

        // JButtons for different search actions
        JButton searchAPIButton = new JButton("Search Open Library");
        JButton searchLocalButton = new JButton("Search My Library");
        JButton addManualButton = new JButton("Add Manual Entry");

        // adding the actions
        // Lambda syntax: (e -> { code }) is shorthand for the ActionListener interface
        searchAPIButton.addActionListener(e -> searchOpenLibrary());
        searchLocalButton.addActionListener(e -> searchLocalLibrary());
        addManualButton.addActionListener(e -> addBookManually());

        searchPanel.add(new JLabel("Search: "));
        searchPanel.add(searchField);
        searchPanel.add(searchAPIButton);
        searchPanel.add(searchLocalButton);
        searchPanel.add(addManualButton);

        // results table located in the center
        String[] columns = {"Title", "Author", "Tags"};
        searchTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Make all cells non-editable
            }
        };
        searchResultsTable = new JTable(searchTableModel); // Assign to instance variable

        JScrollPane scrollPane = new JScrollPane(searchResultsTable);

        // Bottom button to add the selected book
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton addSelectionButton = new JButton("Add Selected Book to Library");
        addSelectionButton.addActionListener(e -> addSelectedBook());
        bottomPanel.add(addSelectionButton);

        //put everything together
        panel.add(searchPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        panel.add(bottomPanel, BorderLayout.SOUTH);

        return panel;
    }

    /** Builds the "My rated books" tab.
     * shows books that the client has rated, with a change button to modify the ratings.
     *
     */
    private JPanel createRatingsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"Title", "Author", "Tags", "Your Rating", "Change Rating"};

        // override isCellEditable to make only the "Change Rating" column editable
        ratedTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // Only column 4 ("Change Rating") is editable
                // Other columns (0-3) are read-only
                return column == 4;
            }
        };

        ratedBooksTable = new JTable(ratedTableModel);

        // Sets a custom renderer and editor for the button column
        ratedBooksTable.getColumnModel().getColumn(4).setCellRenderer(new RatedBooksButtonRenderer());
        ratedBooksTable.getColumnModel().getColumn(4).setCellEditor(new RatedBooksButtonEditor(new JCheckBox()));

        JScrollPane scrollPane = new JScrollPane(ratedBooksTable);

        panel.add(new JLabel("Your Rated Books"), BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;


    }

    /** Builds the "Get Recommendations" Tab
     * has controls for limits and filtering of categories, a table of recommendations,
     * and a "Save" button for each recommendation
     *
     */
    private JPanel createRecommendationsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // controls
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));

        JButton recommendButton = new JButton("Get Recommendations");
        JComboBox<String> limitCombo = new JComboBox<>(new String[]{"5", "10", "15", "20"});
        limitCombo.setSelectedIndex(1); // Default to 10

        folderComboBox = new JComboBox<>(new String[]{"All", "Fantasy", "Sci-Fi", "Mystery",
                "Romance", "Non-Fiction", "Young Adult"});

        recommendButton.addActionListener(e -> generateRecommendations(
                Integer.parseInt((String) limitCombo.getSelectedItem()),
                (String) folderComboBox.getSelectedItem()
        ));

        controlPanel.add(new JLabel("Show:"));
        controlPanel.add(limitCombo);
        controlPanel.add(new JLabel("books in category:"));
        controlPanel.add(folderComboBox);
        controlPanel.add(recommendButton);

        // Recommendations table in the center
        String[] columns = {"Title", "Author", "Tags", "Match Score", "Save"};
        recommendationsTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4; // Only save column is editable
            }
        };

       recommendationsTable = new JTable(recommendationsTableModel);
        recommendationsTable.getColumnModel().getColumn(4).setCellRenderer(new RatedBooksButtonRenderer());
        recommendationsTable.getColumnModel().getColumn(4).setCellEditor(new RecommendationsSaveButtonEditor(new JCheckBox()));

       JScrollPane scrollPane = new JScrollPane(recommendationsTable);

        panel.add(controlPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    /** Builds the "Saved Recommendations" Tab
     * Shows recommendations that were saved before, with a dropdown for filters and a
     * button to remove books.
     *
     */
    private JPanel createSavedPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"Title", "Author", "Tags", "Saved Score", "Folder", "Remove"};
         savedTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5; // Only remove column is editable
            }
        };

        savedTable = new JTable(savedTableModel);
        savedTable.getColumnModel().getColumn(5).setCellRenderer(new RatedBooksButtonRenderer());
        savedTable.getColumnModel().getColumn(5).setCellEditor(new RemoveButtonEditor(new JCheckBox()));

        JScrollPane scrollPane = new JScrollPane(savedTable);

        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JComboBox<String> filterCombo = new JComboBox<>(new String[]{"All", "Fantasy", "Sci-Fi", "Mystery",
                "Romance", "Non-Fiction", "Young Adult"});
        JButton filterButton = new JButton("Filter");

        filterButton.addActionListener(e -> filterSaved((String) filterCombo.getSelectedItem()));

        filterPanel.add(new JLabel("Filter by folder:"));
        filterPanel.add(filterCombo);
        filterPanel.add(filterButton);

        panel.add(filterPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    /** Creates the menu bar with the File and Help menus
     *
     */
    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        // file menu
        JMenu fileMenu = new JMenu("File");
        JMenuItem exportItem = new JMenuItem("Export Saved Recommendations");
        JMenuItem exitItem = new JMenuItem("Exit");

        exportItem.addActionListener(e -> exportSavedRecommendations());
        exitItem.addActionListener(e -> System.exit(0));

        fileMenu.add(exportItem);
        fileMenu.addSeparator();    // Adds a visual separator line in the menu
        fileMenu.add(exitItem);

        // help menu
        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About");

        aboutItem.addActionListener(e -> showAboutDialog());

        helpMenu.add(aboutItem);

        menuBar.add(fileMenu);
        menuBar.add(helpMenu);

        return menuBar;
    }


    //  EVENT HANDLERS
    // These methods are triggered by user actions (button clicks, menu selections, etc.)

    /** Called when the user clicks "Search Open Library"
     * gets info from text field, calls the api client, and updates the search table
     *
     */
    private void searchOpenLibrary() {
        // Get and clean search query from text field
        String query = searchField.getText().trim();

        if (query.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a search term");
            return;  //Exit method early if no query

        }

        try {
            // Call API client to search books (makes HTTP request to Open Library)
            List<Book> results = apiClient.searchBooks(query);
            updateSearchResults(results);
        } catch (Exception e) {
            // Exception handling: Show error dialog if API call fails
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Search failed: " + e.getMessage(),
                    "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    //Searches for books in the local SQLite database
    //Called when user clicks "Search My Library" button
    private void searchLocalLibrary() {
        String query = searchField.getText().trim();
        try {
            // Use BookDAO to search database for books matching the title
            // This uses SQL LIKE query

            List<Book> results = bookDAO.searchBooksByTitle(query);
            updateSearchResults(results);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Search failed: " + e.getMessage(),
                    "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }


    // opens up a dialog to manually enter book information and adds it to the database.
    private void addBookManually() {
        JTextField titleField = new JTextField(20);
        JTextField authorField = new JTextField(20);
        JTextField tagsField = new JTextField(30);

        JPanel panel = new JPanel(new GridLayout(3, 2));
        panel.add(new JLabel("Title:"));
        panel.add(titleField);
        panel.add(new JLabel("Author:"));
        panel.add(authorField);
        panel.add(new JLabel("Tags (comma-separated):"));
        panel.add(tagsField);

        // shows the dialog and blocks other actions until the user clicks OK or cancel
        int result = JOptionPane.showConfirmDialog(this, panel,
                "Add Book Manually", JOptionPane.OK_CANCEL_OPTION);

        // If user clicked OK (not Cancel)
        if (result == JOptionPane.OK_OPTION) {
            String title = titleField.getText().trim();
            String author = authorField.getText().trim();
            String tagsStr = tagsField.getText().trim();

            if (title.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Title is required");
                return;
            }

            Book book = new Book(title, author, new ArrayList<>());

            // Parse comma-separated tags string into list
            if (!tagsStr.isEmpty()) {
                String[] tags = tagsStr.split(",");
                for (String tag : tags) {
                    book.getTags().add(tag.trim());
                }
            }

            try {
                // Save book to the database using BookDAO
                // This will also save tags and create tag-book relationships

                bookDAO.addBookWithTags(book);
                bookDAO.addUserBook(currentUser.getId(), book.getId());
                JOptionPane.showMessageDialog(this, "Book added successfully!");
                loadData(); // Refresh all tables
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Failed to add book: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void generateRecommendations(int limit, String folderFilter) {
        // Disable button and show loading state while we fetch from API
        recommendationsTableModel.setRowCount(0);

        // Validate user has rated books first
        List<Book> ratedBooks;
        try {
            ratedBooks = bookDAO.getBooksByUserId(currentUser.getId());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load your rated books: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (ratedBooks.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "You haven't added any books yet.\nUse the Search tab to add and rate some books first.",
                    "No Books Found", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Build taste profile from books rated 4+ stars
        Set<String> userProfile = new HashSet<>();
        for (Book b : ratedBooks) {
            if (b.getUserRating() != null && b.getUserRating() >= 4.0) {
                for (String tag : b.getTags()) {
                    userProfile.add(tag.toLowerCase().trim());
                }
            }
        }

        if (userProfile.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "You need at least one book rated 4 or 5 stars.\nThe algorithm uses your top-rated books to find matches.",
                    "Not Enough Ratings", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Collect the book titles the user already has so we can exclude them from results
        Set<String> ownedTitles = new HashSet<>();
        for (Book b : ratedBooks) {
            ownedTitles.add(b.getTitle().toLowerCase().trim());
        }

        // Pick search queries: use the folderFilter if set, otherwise use top tags from profile
        List<String> searchQueries = new ArrayList<>();
        if (!folderFilter.equals("All")) {
            searchQueries.add(folderFilter);
        } else {
            // Use up to 3 most representative tags from the user's profile as search queries
            int count = 0;
            for (String tag : userProfile) {
                searchQueries.add(tag);
                if (++count >= 3) break;
            }
        }

        // Use SwingWorker so the API calls don't freeze the UI
        final List<Book> finalRatedBooks = ratedBooks;
        final Set<String> finalUserProfile = userProfile;
        final Set<String> finalOwnedTitles = ownedTitles;

        SwingWorker<List<Book>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Book> doInBackground() throws Exception {
                // Fetch candidate books from Open Library for each search query
                List<Book> candidates = new ArrayList<>();
                for (String query : searchQueries) {
                    try {
                        List<Book> results = apiClient.searchBySubject(query);
                        for (Book book : results) {
                            // Fetch full tags for each result
                            apiClient.fetchWorkDetails(book);
                            // Exclude books the user already has
                            if (!finalOwnedTitles.contains(book.getTitle().toLowerCase().trim())) {
                                candidates.add(book);
                            }
                        }
                    } catch (Exception e) {
                        // If one query fails, continue with the others
                        System.err.println("API search failed for query '" + query + "': " + e.getMessage());
                    }
                }
                return candidates;
            }

            @Override
            protected void done() {
                try {
                    List<Book> candidates = get();

                    if (candidates.isEmpty()) {
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "Couldn't fetch books from Open Library. Check your internet connection.",
                                "No Results", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }

                    // Run the Jaccard recommender against the API results
                    List<Book> recommendations = recommender.getRecommendations(finalRatedBooks, candidates, limit);
                    currentRecommendations = recommendations;
                    recommendationsTableModel.setRowCount(0);

                    if (recommendations.isEmpty()) {
                        JOptionPane.showMessageDialog(MainFrame.this,
                                "No strong matches found. Try rating more books or using 'All' categories.",
                                "No Matches", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }

                    for (Book book : recommendations) {
                        Set<String> bookTags = new HashSet<>();
                        if (book.getTags() != null) {
                            for (String tag : book.getTags()) bookTags.add(tag.toLowerCase().trim());
                        }
                        double score = recommender.calculateJaccardSimilarity(
                                finalUserProfile, new HashSet<>(book.getTags() != null ? book.getTags() : new ArrayList<>()));
                        String tags = book.getTags() != null ? String.join(", ", book.getTags()) : "";
                        recommendationsTableModel.addRow(new Object[]{
                                book.getTitle(),
                                book.getAuthor(),
                                tags,
                                String.format("%.2f", score),
                                "Save"
                        });
                    }

                } catch (Exception e) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Failed to generate recommendations: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                    e.printStackTrace();
                }
            }
        };

        // Show a loading message in the table while fetching
        recommendationsTableModel.addRow(new Object[]{"Searching Open Library...", "", "", "", ""});
        worker.execute();
    }


    /* Calculates the jaccard similarity between a book's tags and the user's profile.
    User profile is built from tags of books rated 4 or higher
     */
    private double calculateScore(Book book, List<Book> ratedBooks) {
        Set<String> userProfile = new HashSet<>();
        for (Book rated : ratedBooks) {
            if (rated.getUserRating() != null && rated.getUserRating() >= 4) {
                for (String tag : rated.getTags()) {
                    userProfile.add(tag.toLowerCase().trim());
                }
            }
        }

        Set<String> bookTags = new HashSet<>();
        if (book.getTags() != null) {
            for (String tag : book.getTags()) {
                bookTags.add(tag.toLowerCase().trim());
            }
        }
        // delegate the actual calculation to the recommenderalgorithm class
        return recommender.calculateJaccardSimilarity(userProfile, bookTags);
    }

    private void loadData() {
        try {
            // Load rated books
            loadRatedBooks();

            // Load saved recommendations
            loadSavedRecommendations();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load data: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    //fetches rated books from the database and populates the rated books table
    private void loadRatedBooks() throws Exception {
        List<Book> books = bookDAO.getBooksByUserId(currentUser.getId());

        currentRatedBooks = books;
        ratedTableModel.setRowCount(0);
        for (Book book : books) {
                String tags = String.join(", ", book.getTags());
                String ratingDisplay = (book.getUserRating() != null) ? book.getUserRating().toString() : "Not rated";
                String buttonText = (book.getUserRating() != null) ? "Change" : "Rate";
                ratedTableModel.addRow(new Object[]{
                        book.getTitle(),
                        book.getAuthor(),
                        tags,
                        ratingDisplay,
                        buttonText
                });
        }
    }

    // same as above class but for saved recommendations
    private void loadSavedRecommendations() throws Exception {
        List<Book> saved = bookDAO.getSavedRecommendations(currentUser.getId());
        currentSavedBooks = saved;

        savedTableModel.setRowCount(0);
        // Note: Need to modify Book class to store folder name and saved score
        // For now, we'll use placeholders
        for (Book book : saved) {
            String tags = String.join(", ", book.getTags());
            savedTableModel.addRow(new Object[]{
                    book.getTitle(),
                    book.getAuthor(),
                    tags,
                    String.format("%.2f", book.getUserRating()),
                    book.getFolderName(),
                    "Remove"
            });
        }
    }

    /** Updates the search results table with a new list of books
     * because fetching the tags for each book from the API is slow, we display a
     * placeholder "(loading tags)" and start a task running in the background for each book
     * @param books - from API or the local database
     */
    private void updateSearchResults(List<Book> books) {
        currentSearchResults = books;
        searchTableModel.setRowCount(0);

        for (int i = 0; i < books.size(); i++) {
            Book book = books.get(i);
            String tagsDisplay = "(loading tags)"; // this is the placeholder

            searchTableModel.addRow(new Object[]{
                    book.getTitle(),
                    book.getAuthor(),
                    tagsDisplay
            });

            // start a task to fetch tags for this book in the background
            // we need the row index in order to update the row later
            final int rowIndex = i;
            fetchTagsForBook(book, rowIndex);
        }
    }

    /** Uses SwingWorker to fetch the book detail with tags from the Open Library
     * in the background, thenn updates the table row.
     * @param book - the books whose tags are needed
     * @param rowIndex - row where this book is displayed
     */
    private void fetchTagsForBook(Book book, int rowIndex) {
        SwingWorker<List<String>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                // Fetch tags from Open Library work API
                if (book.getOpenLibraryID() != null && !book.getOpenLibraryID().isEmpty()) {
                    apiClient.fetchWorkDetails(book); // this populates the book's tags
                }
                return book.getTags(); // returns list (may be empty)
            }

            @Override
            protected void done() {
                try {
                    List<String> tags = get(); // gets the fetched tags
                    // Updates the table
                    SwingUtilities.invokeLater(() -> {
                        // Ensure row still exists (search might have been cleared)
                        if (rowIndex < searchTableModel.getRowCount()) {
                            String tagsStr = (tags != null && !tags.isEmpty())
                                    ? String.join(", ", tags)
                                    : "(no tags)";
                            searchTableModel.setValueAt(tagsStr, rowIndex, 2);
                        }
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                    // On error, set to "(error loading tags)"
                    SwingUtilities.invokeLater(() -> {
                        if (rowIndex < searchTableModel.getRowCount()) {
                            searchTableModel.setValueAt("(error)", rowIndex, 2);
                        }
                    });
                }
            }
        };
        worker.execute();
    }

    // adds the currently selected book in the search results to the user's library
    // checks for duplicates, fetches tags if needed and saves to the database
    private void addSelectedBook(){
        int selectedRow = searchResultsTable.getSelectedRow();
        if(selectedRow == -1){
            JOptionPane.showMessageDialog(this, "Please select a book first.");
            return;
        }

        // convert view index to model index in case the table is sorted.
        int modelRow = searchResultsTable.convertRowIndexToModel(selectedRow);

        if (currentSearchResults == null || modelRow >= currentSearchResults.size()) {
            JOptionPane.showMessageDialog(this, "Error: No book data for selected row.");
            return;
        }

        Book selectedBook = currentSearchResults.get(modelRow);

        try {
            // Check if already in library (by OpenLibrary ID)
            if (selectedBook.getOpenLibraryID() != null &&
                    bookDAO.bookExists(selectedBook.getOpenLibraryID())) {
                JOptionPane.showMessageDialog(this, "This book is already in your library.");
                return;
            }

            // If the tags are still null or empty, fetches them now (should have been fetched already)
            if (selectedBook.getTags() == null || selectedBook.getTags().isEmpty()) {
                apiClient.fetchWorkDetails(selectedBook);
            }

            // Add book to database (including tags)
            bookDAO.addBookWithTags(selectedBook);
            bookDAO.addUserBook(currentUser.getId(), selectedBook.getId());
            // Prompt user to rate the book immediately after adding
            String[] options = {"1", "2", "3", "4", "5"};
            String selected = (String) JOptionPane.showInputDialog(
                    this,
                    "Book added! Would you like to rate \"" + selectedBook.getTitle() + "\" now?\n(1 = Poor, 5 = Excellent)",
                    "Rate Book",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    "3");

            if (selected != null) {
                int rating = Integer.parseInt(selected);
                bookDAO.rateBook(currentUser.getId(), selectedBook.getId(), rating);
                JOptionPane.showMessageDialog(this, "Book added and rated " + rating + "/5 — check your Rated Books tab!");
            } else {
                JOptionPane.showMessageDialog(this, "Book added successfully! You can rate it later from the Rated Books tab.");
            }

            loadData();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to add book: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }

    }

    // exports the saved recommendtions to a csv file
    private void exportSavedRecommendations() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Export Saved Recommendations");
        fileChooser.setSelectedFile(new java.io.File("saved_recommendations.csv"));

        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {

                java.io.File file = fileChooser.getSelectedFile();
                // Add .csv extension if not present
                if (!file.getName().toLowerCase().endsWith(".csv")) {
                    file = new java.io.File(file.getAbsolutePath() + ".csv");
                }

                try (java.io.PrintWriter writer = new java.io.PrintWriter(file)) {
                    // Write CSV header
                    writer.println("Title,Author,Tags,Score,Folder");

                    // Fetch saved recommendations from database
                    List<Book> saved = bookDAO.getSavedRecommendations(currentUser.getId());

                    for (Book book : saved) {
                        // Escape each field to handle commas, quotes, or newlines
                        String title = escapeCSV(book.getTitle());
                        String author = escapeCSV(book.getAuthor());
                        String tags = escapeCSV(String.join(", ", book.getTags()));
                        String score = String.format("%.2f",
                                book.getUserRating() != null ? book.getUserRating() : 0.0);
                        // Folder name is currently stored as a placeholder; adjust if you add folder support
                        String folder = "General";

                        // Write one CSV row
                        writer.println(title + "," + author + "," + tags + "," + score + "," + folder);
                    }

                    JOptionPane.showMessageDialog(this, "Export completed successfully!");
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                    e.printStackTrace(); // for debugging
                }
        }
    }

    /**
     * Escapes a string for safe inclusion in a CSV field.
     * If the string contains commas, quotes, or newlines, it is wrapped in double quotes
     * and any existing quotes are doubled ("").
     * @param value the raw string
     * @return a CSV‑safe string
     */
    private String escapeCSV(String value) {
        if (value == null) return "";
        // If the value contains special characters, quote it and escape quotes
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            value = value.replace("\"", "\"\"");
            return "\"" + value + "\"";
        }
        return value;
    }

    private void showAboutDialog() {
        String aboutText = "Book Recommendation System\n" +
                "Version 1.0\n" +
                "Developed for IB Computer Science HL IA\n" +
                "Client: Ms. A\n" +
                "\nFeatures:\n" +
                "• Search books via Open Library API\n" +
                "• Rate books and build your profile\n" +
                "• Get personalized recommendations\n" +
                "• Save recommendations to folders\n" +
                "\nAlgorithm: Jaccard Similarity\n" +
                "Database: SQLite";

        JOptionPane.showMessageDialog(this, aboutText, "About", JOptionPane.INFORMATION_MESSAGE);
    }

    private void filterSaved(String folder) {
        // Implementation for filtering saved recommendations
        try {
            List<Book> filtered;
            if (folder.equals("All")) {
                filtered = bookDAO.getSavedRecommendations(currentUser.getId());
            } else {
                filtered = bookDAO.getSavedRecommendationsByFolder(currentUser.getId(), folder);
            }

            // Update table model
            savedTableModel.setRowCount(0);
            currentSavedBooks = filtered;
            for (Book book : filtered) {
                String tags = String.join(", ", book.getTags());
                savedTableModel.addRow(new Object[]{
                        book.getTitle(),
                        book.getAuthor(),
                        tags,
                        String.format("%.2f", book.getUserRating()),
                        book.getFolderName(),
                        "Remove"
                });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Filter failed: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    // RATED BOOKS BUTTON RENDERER
    class RatedBooksButtonRenderer extends JButton implements javax.swing.table.TableCellRenderer {
        public RatedBooksButtonRenderer() {
            setOpaque(true);
        }

        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            setText((value == null) ? "" : value.toString());
            return this;
        }
    }

    //  RATED BOOKS BUTTON EDITOR
    class RatedBooksButtonEditor extends DefaultCellEditor {
        private JButton button;
        private String label;
        private boolean isPushed;
        private int currentRow;

        public RatedBooksButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            currentRow = row;
            label = (value == null) ? "" : value.toString();
            button.setText(label);
            isPushed = true;
            return button;
        }

        public Object getCellEditorValue() {
            if (isPushed) {
                handleRatingButton(currentRow);
            }
            isPushed = false;
            return label;
        }

        private void handleRatingButton(int row) {
            if (currentRatedBooks == null || row >= currentRatedBooks.size()) return;
            Book book = currentRatedBooks.get(row);

            // Show rating dialog with options 1-5
            String[] options = {"1", "2", "3", "4", "5"};
            String currentRating = (book.getUserRating() != null) ? book.getUserRating().toString() : "3";
            String selected = (String) JOptionPane.showInputDialog(
                    MainFrame.this,
                    "Select rating for " + book.getTitle() + ":",
                    "Rate Book",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    currentRating);

            if (selected != null) {
                try {
                    int rating = Integer.parseInt(selected);
                    bookDAO.rateBook(currentUser.getId(), book.getId(), rating);
                    loadRatedBooks(); // refresh table
                    JOptionPane.showMessageDialog(MainFrame.this, "Rating saved successfully!");
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(MainFrame.this, "Failed to save rating: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                    e.printStackTrace();
                }
            }
        }
    }

    // RECOMMENDATIONS SAVE BUTTON EDITOR
    class RecommendationsSaveButtonEditor extends DefaultCellEditor {
        private JButton button;
        private String label;
        private boolean isPushed;
        private int currentRow;

        public RecommendationsSaveButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            currentRow = row;
            label = (value == null) ? "" : value.toString();
            button.setText(label);
            isPushed = true;
            return button;
        }

        public Object getCellEditorValue() {
            if (isPushed) {
                handleSaveButton(currentRow);
            }
            isPushed = false;
            return label;
        }

        private void handleSaveButton(int row) {
            if (currentRecommendations == null || row >= currentRecommendations.size()) return;
            Book book = currentRecommendations.get(row);

            // Ask which folder to save to
            String[] folders = {"Fantasy", "Sci-Fi", "Mystery", "Romance", "Non-Fiction", "Young Adult", "General"};
            String selectedFolder = (String) JOptionPane.showInputDialog(
                    MainFrame.this,
                    "Save \"" + book.getTitle() + "\" to folder:",
                    "Save Recommendation",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    folders,
                    "General");

            if (selectedFolder != null) {
                try {
                    // API books have id=0 — they must be persisted to the DB first
                    // so the foreign key in saved_recommendations can resolve
                    if (book.getId() == 0) {
                        boolean exists = book.getOpenLibraryID() != null
                                && !book.getOpenLibraryID().isEmpty()
                                && bookDAO.bookExists(book.getOpenLibraryID());
                        if (!exists) {
                            bookDAO.addBookWithTags(book); // sets book.getId() internally
                        } else {
                            List<Book> matches = bookDAO.searchBooksByTitle(book.getTitle());
                            if (!matches.isEmpty()) {
                                book.setId(matches.get(0).getId());
                            }
                        }
                    }

                    // Get the score from the table
                    String scoreStr = (String) recommendationsTableModel.getValueAt(row, 3);
                    double score = Double.parseDouble(scoreStr);
                    bookDAO.saveRecommendation(currentUser.getId(), book.getId(), score, selectedFolder);
                    loadSavedRecommendations();
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "\"" + book.getTitle() + "\" saved to " + selectedFolder + "!");
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Failed to save recommendation: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                    e.printStackTrace();
                }
            }
        }
    }

    // SAVED RECOMMENDATIONS REMOVE BUTTON EDITOR
    class RemoveButtonEditor extends DefaultCellEditor {
        private JButton button;
        private String label;
        private boolean isPushed;
        private int currentRow;

        public RemoveButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.addActionListener(e -> fireEditingStopped());
        }

        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            currentRow = row;
            label = (value == null) ? "" : value.toString();
            button.setText(label);
            isPushed = true;
            return button;
        }

        public Object getCellEditorValue() {
            if (isPushed) {
                handleRemoveButton(currentRow);
            }
            isPushed = false;
            return label;
        }

        private void handleRemoveButton(int row) {
            if (currentSavedBooks == null || row >= currentSavedBooks.size()) return;
            Book book = currentSavedBooks.get(row);

            int confirm = JOptionPane.showConfirmDialog(
                    MainFrame.this,
                    "Remove \"" + book.getTitle() + "\" from saved recommendations?",
                    "Confirm Remove",
                    JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    bookDAO.removeSavedRecommendation(currentUser.getId(), book.getId());
                    loadSavedRecommendations();
                    JOptionPane.showMessageDialog(MainFrame.this, "Removed successfully!");
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Failed to remove: " + e.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                    e.printStackTrace();
                }
            }
        }
    }


    public static void main(String[] args) {

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        // initialize database
        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseConnection.initializeDatabase();
                MainFrame frame = new MainFrame();
                frame.setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Failed to start application: " + e.getMessage(),
                        "Fatal Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

}
