package bookrecommender.api;


import bookrecommender.model.Book;
import com.google.gson.*;
import java.net.URI;
import java.net.http.*;
import java.util.*;



public class OpenLibraryClient {

    private static final String BASE_URL = "https://openlibrary.org/search.json";
    private final HttpClient httpClient;

    public OpenLibraryClient(){
        this.httpClient = HttpClient.newHttpClient();
    }

    public List<Book> searchBooks(String query) throws Exception{
        String encodedQuery = query.replace(" ", "+");
        String url = BASE_URL + "?title=" + encodedQuery + "&limit=10";

        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());


        return parseSearchResponse(response.body());
    }

    // Used by the Recommendations tab — searches by subject/genre
    public List<Book> searchBySubject(String subject) throws Exception {
        String encodedSubject = subject.replace(" ", "+");
        String url = BASE_URL + "?subject=" + encodedSubject + "&limit=15&fields=title,author_name,subject,key";

        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        return parseSearchResponse(response.body());
    }


    private List<Book> parseSearchResponse(String json){
        List<Book> books = new ArrayList<>();
        JsonParser parser = new JsonParser();
        JsonObject root = parser.parse(json).getAsJsonObject();
        JsonArray docs = root.getAsJsonArray("docs");

        for (JsonElement doc : docs){
            JsonObject bookJson = doc.getAsJsonObject();
            Book book = new Book();


            // extracting the title
            if (bookJson.has("title")){
                book.setTitle(bookJson.get("title").getAsString());
            }

            // extracting author - will take the first author
            if (bookJson.has("author_name")){
                JsonArray authors = bookJson.getAsJsonArray("author_name");
                if (authors.size() > 0){
                    book.setAuthor(authors.get(0).getAsString());
                }
            }

            // extracting subjects as tags
            List<String> tags = new ArrayList<>();
            if (bookJson.has("subject")){
                JsonArray subjects = bookJson.getAsJsonArray("subject");
                for (JsonElement subject : subjects){
                    tags.add(toTitleCase(subject.getAsString()));
                }
            }
            book.setTags(tags);

            // extracting the open Library ID
            if (bookJson.has("key")){
                String key = bookJson.get("key").getAsString();
                book.setOpenLibraryID(key.replace("/works/", "").trim());
            }

            books.add(book);

        }
        return books;


    }

    // Converts "fantasy fiction" -> "Fantasy Fiction" so tags match user's rated book tags
    private String toTitleCase(String input) {
        if (input == null || input.isEmpty()) return input;
        String[] words = input.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1).toLowerCase())
                        .append(" ");
            }
        }
        return sb.toString().trim();
    }


    public void fetchWorkDetails(Book book) throws Exception {
        if (book.getOpenLibraryID() == null || book.getOpenLibraryID().isEmpty()) {
            return;
        }
        String url = "https://openlibrary.org/works/" + book.getOpenLibraryID() + ".json";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            return;
        }

        JsonObject workJson = JsonParser.parseString(response.body()).getAsJsonObject();
        if (workJson.has("subjects")) {
            // Merge work-level subjects with the tags already found from search
            Set<String> merged = new LinkedHashSet<>();
            if (book.getTags() != null) merged.addAll(book.getTags());
            JsonArray subjects = workJson.getAsJsonArray("subjects");
            for (JsonElement subj : subjects) {
                merged.add(toTitleCase(subj.getAsString()));
            }
            book.setTags(new ArrayList<>(merged));
        }
    }
}
