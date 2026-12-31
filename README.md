# Book Recommendation System

A Java desktop app that recommends books based on the themes a reader likes, not just the genre. I built it as my IB Computer Science internal assessment for a real client who wanted suggestions based on specific themes.

## What it does

- Search books through the Open Library API
- Rate books, with inline star ratings
- Build a taste profile from the tags of books rated 4 stars or higher
- Rank unrated books by how closely their tags match that profile
- Save recommendations into folders and export them to CSV

## How the recommendations work

The app uses **Jaccard similarity**: the number of tags two sets share, divided by the total number of different tags in both. A score of 0 means no overlap and 1 means identical tags. Each book's score is calculated against the user's profile, and the highest scores appear first.

## Built with

- Java and Java Swing for the interface
- SQLite for storage (via sqlite-jdbc)
- Gson for reading JSON
- Open Library API for book data

## Project structure

`algorithm` (similarity), `api` (Open Library client), `DAO` (database access), `gui` (Swing interface), `model`, `utils`

## Design notes

- **Database.** Users, books, tags, ratings and saved recommendations are stored in a relational SQLite database with [number] tables.
- **Tags need a second API call.** Open Library's search results don't include subject tags, so the app fetches them with one extra call per book. Doing this on the main thread froze the interface, so I moved it to background threads with `SwingWorker`.
- **Offline behaviour.** If the network is unavailable, the app shows an error instead of crashing.
- **Testing.** I tested it against 8 success criteria with my client, and it met all 8.

## Run it

You need Java 11 or newer. Open the project in IntelliJ IDEA, make sure the jars in `lib` are on the classpath, and run bookrecommender.gui.MainFrame. The database file is created automatically on first launch.

## Known limitations and next steps

- Tags on Open Library are inconsistent, which affects recommendation quality.
- Similarity scores are often low because books share few tags. Weighting rare tags more heavily than common ones is the next improvement.

## Screenshots

![Search and add books](screenshots/search.png)
![Adding a book](screenshots/adding.png)
![My rated books](screenshots/ratedbooks.png)
![Recommendations](screenshots/recommendations.png)
