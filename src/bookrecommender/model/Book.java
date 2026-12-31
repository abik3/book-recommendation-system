package bookrecommender.model;

import java.util.List;

public class Book {
    private int id;
    private String title;
    private String author;
    private List<String> tags;
    private Double userRating; // this will be a null value if not rated
    private String openLibraryID;
    private String folderName;

    // creating constructor, getters and the setters.
    public Book (String title, String author, List<String> tags) {
        this.title = title;
        this.author = author;
        this.tags = tags;

    }

    // creating an empty book object that can later be filled with data.
    // this will be used when the Gson library converts JSON into a book object
    // this also makes creating a book object flexible in the case that i don't have all the data available
    public Book() {}


    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public Double getUserRating() {
        return userRating;
    }

    public void setUserRating(Double userRating) {
        this.userRating = userRating;
    }

    public String getOpenLibraryID() {
        return openLibraryID;
    }

    public void setOpenLibraryID(String openLibraryID) {
        this.openLibraryID = openLibraryID;
    }

    public String getFolderName() {
        return folderName;
    }

    public void setFolderName(String folderName) {
        this.folderName = folderName;
    }

    //helper method for tags
    public String getTagsAsString() {
        if (tags == null || tags.isEmpty()) {
            return "";
        }
        return String.join(", ", tags);
    }

    // helper method for rating display
    public String getRatingDisplay() {
        if (userRating == null) {
            return "Not rated";
        }
        return String.valueOf(userRating);
    }
}
