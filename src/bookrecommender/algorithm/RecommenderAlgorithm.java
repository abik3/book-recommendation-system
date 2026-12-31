package bookrecommender.algorithm;

import bookrecommender.model.Book;
import java.util.*;

public class RecommenderAlgorithm {

    // calculates the Jaccard similarity between two sets of tags

    public double calculateJaccardSimilarity(Set<String> set1, Set<String> set2){
        if (set1.isEmpty() || set2.isEmpty()){
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);

        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);

        return (double) intersection.size() / union.size();
    }

    // gets the recommendations for the user based on their rated books

    public List<Book> getRecommendations(List<Book> ratedBooks, List<Book> candidateBooks, int limit){
        // first, build the user profile from their highly rated books(4-5 stars)
        Set<String> userProfile = new HashSet<>();
        for (Book ratedBook : ratedBooks){
            if (ratedBook.getUserRating() != null &&  ratedBook.getUserRating() >= 4.0){
                for (String tag : ratedBook.getTags()) {
                    userProfile.add(tag.toLowerCase().trim());
                }
            }
        }

        if (userProfile.isEmpty()){
            return new ArrayList<>();
        }

        // secondly, calculate similarity scores

        Map<Book, Double> scoredBooks = new HashMap<>();
        for (Book candidate : candidateBooks){
            Set<String> candidateTags = new HashSet<>();
            if (candidate.getTags() != null) {
                for (String tag : candidate.getTags()) {
                    candidateTags.add(tag.toLowerCase().trim());
                }
            }
            double similarity = calculateJaccardSimilarity(userProfile, candidateTags);

            scoredBooks.put(candidate, similarity);
        }


        // thirdly, sort the score by descending order.
        List<Map.Entry<Book, Double>> sortedEntries = new ArrayList<>(scoredBooks.entrySet());
        sortedEntries.sort((a,b) -> Double.compare(b.getValue(), a.getValue()));

        // fourthly, return top N recommendation
        List<Book> recommendations = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, sortedEntries.size()); i++){
            Book book = sortedEntries.get(i).getKey();
            recommendations.add(book);
        }
         return recommendations;
    }
}
