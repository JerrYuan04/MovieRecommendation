package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Collect;
import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.entity.NotInterested;
import com.movie.recommendation.entity.Rating;
import com.movie.recommendation.entity.User;
import com.movie.recommendation.entity.WatchHistory;
import com.movie.recommendation.service.CollectService;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.NotInterestedService;
import com.movie.recommendation.service.RatingService;
import com.movie.recommendation.service.RecommendationService;
import com.movie.recommendation.service.UserService;
import com.movie.recommendation.service.WatchHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RecommendationServiceImpl implements RecommendationService {

    private static final int DEFAULT_LIMIT = 10;
    private static final double CF_WEIGHT = 0.72;
    private static final double CONTENT_WEIGHT = 0.28;

    @Autowired
    private MovieService movieService;

    @Autowired
    private RatingService ratingService;

    @Autowired
    private WatchHistoryService watchHistoryService;

    @Autowired
    private CollectService collectService;

    @Autowired
    private NotInterestedService notInterestedService;

    @Autowired
    private UserService userService;

    @Override
    public List<Movie> getRecommendedMovies(Integer userId) {
        if (userId == null) {
            return scoreAndLimit(movieService.findTopRated(DEFAULT_LIMIT), Collections.emptyMap(), DEFAULT_LIMIT);
        }

        List<Movie> allMovies = movieService.findAll();
        if (allMovies.isEmpty()) {
            return Collections.emptyList();
        }
        User user = userService.findById(userId);

        Map<Integer, Movie> movieMap = allMovies.stream()
                .filter(movie -> movie.getMovieId() != null)
                .collect(Collectors.toMap(Movie::getMovieId, movie -> movie, (left, right) -> left, LinkedHashMap::new));

        List<Rating> allRatings = ratingService.findAll();
        List<Collect> allCollects = collectService.findAll();
        List<WatchHistory> watchHistories = watchHistoryService.findByUserId(userId);

        Map<Integer, Map<Integer, Double>> ratingsByUser = groupRatingsByUser(allRatings);
        Map<Integer, Set<Integer>> collectsByUser = groupCollectsByUser(allCollects);
        Set<Integer> watchedMovieIds = watchHistories.stream()
                .map(WatchHistory::getMovieId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Integer> collectedMovieIds = collectsByUser.getOrDefault(userId, Collections.emptySet());
        Set<Integer> ratedMovieIds = ratingsByUser.getOrDefault(userId, Collections.emptyMap()).keySet();
        Set<Integer> interactedMovieIds = new HashSet<>();
        interactedMovieIds.addAll(watchedMovieIds);
        interactedMovieIds.addAll(collectedMovieIds);
        interactedMovieIds.addAll(ratedMovieIds);
        Set<Integer> blockedMovieIds = notInterestedService.findByUserId(userId).stream()
                .map(NotInterested::getMovieId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        interactedMovieIds.addAll(blockedMovieIds);

        Map<String, Double> interestVector = buildUserInterestVector(userId, movieMap, ratingsByUser, collectedMovieIds, watchHistories);
        Map<Integer, Double> collaborativeScores = calculateCollaborativeScores(userId, movieMap.keySet(), ratingsByUser, collectsByUser, interactedMovieIds);
        Map<Integer, Double> contentScores = calculateContentScores(movieMap.values(), interestVector, interactedMovieIds);

        Map<Integer, Double> hybridScores = new HashMap<>();
        for (Movie movie : allMovies) {
            Integer movieId = movie.getMovieId();
            if (movieId == null || interactedMovieIds.contains(movieId) || !matchesUserPreference(movie, user)) {
                continue;
            }
            double cfScore = collaborativeScores.getOrDefault(movieId, 0.0);
            double contentScore = contentScores.getOrDefault(movieId, 0.0);
            double ratingScore = normalizeRating(movie.getRating()) * 0.12;
            double hybridScore = CF_WEIGHT * cfScore + CONTENT_WEIGHT * contentScore + ratingScore;
            if (hybridScore > 0) {
                hybridScores.put(movieId, hybridScore);
            }
        }

        if (hybridScores.size() < DEFAULT_LIMIT) {
            addTopRatedFallback(allMovies, interactedMovieIds, hybridScores, user);
        }
        if (hybridScores.size() < DEFAULT_LIMIT) {
            addTopRatedFallback(allMovies, blockedMovieIds, hybridScores, user);
        }

        return hybridScores.entrySet().stream()
                .sorted(Comparator
                        .<Map.Entry<Integer, Double>, Double>comparing(entry -> ratingOf(movieMap.get(entry.getKey()))).reversed()
                        .thenComparing(Map.Entry.<Integer, Double>comparingByValue().reversed()))
                .limit(DEFAULT_LIMIT)
                .map(entry -> withRecommendationScore(movieMap.get(entry.getKey()), entry.getValue()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private Map<Integer, Map<Integer, Double>> groupRatingsByUser(List<Rating> ratings) {
        Map<Integer, Map<Integer, Double>> result = new HashMap<>();
        for (Rating rating : ratings) {
            if (rating.getUserId() == null || rating.getMovieId() == null || rating.getScore() == null) {
                continue;
            }
            result.computeIfAbsent(rating.getUserId(), key -> new HashMap<>())
                    .put(rating.getMovieId(), rating.getScore());
        }
        return result;
    }

    private Map<Integer, Set<Integer>> groupCollectsByUser(List<Collect> collects) {
        Map<Integer, Set<Integer>> result = new HashMap<>();
        for (Collect collect : collects) {
            if (collect.getUserId() == null || collect.getMovieId() == null) {
                continue;
            }
            result.computeIfAbsent(collect.getUserId(), key -> new HashSet<>()).add(collect.getMovieId());
        }
        return result;
    }

    private Map<String, Double> buildUserInterestVector(Integer userId, Map<Integer, Movie> movieMap,
                                                       Map<Integer, Map<Integer, Double>> ratingsByUser,
                                                       Set<Integer> collectedMovieIds,
                                                       List<WatchHistory> watchHistories) {
        Map<String, Double> vector = new HashMap<>();

        for (Integer movieId : collectedMovieIds) {
            addMovieFeatures(vector, movieMap.get(movieId), 3.0);
        }

        Map<Integer, Double> userRatings = ratingsByUser.getOrDefault(userId, Collections.emptyMap());
        for (Map.Entry<Integer, Double> entry : userRatings.entrySet()) {
            double weight = Math.max(0.3, entry.getValue() / 5.0) * 2.0;
            addMovieFeatures(vector, movieMap.get(entry.getKey()), weight);
        }

        for (WatchHistory history : watchHistories) {
            addMovieFeatures(vector, movieMap.get(history.getMovieId()), 1.0);
        }

        normalizeVector(vector);
        return vector;
    }

    private Map<Integer, Double> calculateCollaborativeScores(Integer userId, Collection<Integer> movieIds,
                                                              Map<Integer, Map<Integer, Double>> ratingsByUser,
                                                              Map<Integer, Set<Integer>> collectsByUser,
                                                              Set<Integer> interactedMovieIds) {
        Map<Integer, Double> scores = new HashMap<>();
        Map<Integer, Double> userRatings = ratingsByUser.getOrDefault(userId, Collections.emptyMap());
        Set<Integer> userCollects = collectsByUser.getOrDefault(userId, Collections.emptySet());
        Set<Integer> neighborIds = new HashSet<>();
        neighborIds.addAll(ratingsByUser.keySet());
        neighborIds.addAll(collectsByUser.keySet());
        neighborIds.remove(userId);

        Map<Integer, Double> similarities = new HashMap<>();
        for (Integer neighborId : neighborIds) {
            double similarity = calculateUserSimilarity(userRatings, ratingsByUser.getOrDefault(neighborId, Collections.emptyMap()),
                    userCollects, collectsByUser.getOrDefault(neighborId, Collections.emptySet()));
            if (similarity > 0) {
                similarities.put(neighborId, similarity);
            }
        }

        for (Integer movieId : movieIds) {
            if (interactedMovieIds.contains(movieId)) {
                continue;
            }
            double weightedScore = 0.0;
            double totalSimilarity = 0.0;

            for (Map.Entry<Integer, Double> entry : similarities.entrySet()) {
                Integer neighborId = entry.getKey();
                double neighborPreference = 0.0;
                Map<Integer, Double> neighborRatings = ratingsByUser.getOrDefault(neighborId, Collections.emptyMap());
                if (neighborRatings.containsKey(movieId)) {
                    neighborPreference = neighborRatings.get(movieId);
                } else if (collectsByUser.getOrDefault(neighborId, Collections.emptySet()).contains(movieId)) {
                    neighborPreference = 4.6;
                }

                if (neighborPreference > 0) {
                    weightedScore += entry.getValue() * neighborPreference;
                    totalSimilarity += Math.abs(entry.getValue());
                }
            }

            if (totalSimilarity > 0) {
                scores.put(movieId, normalizeRating(weightedScore / totalSimilarity));
            }
        }
        return scores;
    }

    private Map<Integer, Double> calculateContentScores(Collection<Movie> movies, Map<String, Double> interestVector,
                                                        Set<Integer> interactedMovieIds) {
        if (interestVector.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Integer, Double> scores = new HashMap<>();
        for (Movie movie : movies) {
            if (movie.getMovieId() == null || interactedMovieIds.contains(movie.getMovieId())) {
                continue;
            }
            Map<String, Double> movieVector = new HashMap<>();
            addMovieFeatures(movieVector, movie, 1.0);
            normalizeVector(movieVector);
            double score = cosineSimilarity(interestVector, movieVector);
            if (score > 0) {
                scores.put(movie.getMovieId(), score);
            }
        }
        return scores;
    }

    private double calculateUserSimilarity(Map<Integer, Double> ratings1, Map<Integer, Double> ratings2,
                                           Set<Integer> collects1, Set<Integer> collects2) {
        double ratingSimilarity = cosineSimilarity(ratings1, ratings2);
        double collectSimilarity = jaccardSimilarity(collects1, collects2);

        if (ratingSimilarity == 0 && collectSimilarity == 0) {
            return 0;
        }
        if (ratingSimilarity == 0) {
            return collectSimilarity;
        }
        if (collectSimilarity == 0) {
            return ratingSimilarity;
        }
        return 0.65 * ratingSimilarity + 0.35 * collectSimilarity;
    }

    private void addMovieFeatures(Map<String, Double> vector, Movie movie, double weight) {
        if (movie == null || weight <= 0) {
            return;
        }
        addFeature(vector, "type:" + movie.getType(), weight * 2.0);
        addTextFeatures(vector, "tag:", movie.getTags(), weight * 1.5);
        addTextFeatures(vector, "actor:", movie.getActors(), weight * 0.8);
        addTextFeatures(vector, "director:", movie.getDirectors(), weight);
    }

    private void addFeature(Map<String, Double> vector, String feature, double weight) {
        if (feature == null || feature.endsWith("null") || feature.trim().isEmpty()) {
            return;
        }
        vector.merge(feature.trim().toLowerCase(), weight, Double::sum);
    }

    private void addTextFeatures(Map<String, Double> vector, String prefix, String text, double weight) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        for (String item : text.split("[,，/、|\\s]+")) {
            if (!item.trim().isEmpty()) {
                addFeature(vector, prefix + item, weight);
            }
        }
    }

    private <K> void normalizeVector(Map<K, Double> vector) {
        double norm = Math.sqrt(vector.values().stream().mapToDouble(value -> value * value).sum());
        if (norm == 0) {
            return;
        }
        List<K> keys = new ArrayList<>(vector.keySet());
        for (K key : keys) {
            vector.put(key, vector.get(key) / norm);
        }
    }

    private <K> double cosineSimilarity(Map<K, Double> vector1, Map<K, Double> vector2) {
        if (vector1.isEmpty() || vector2.isEmpty()) {
            return 0;
        }
        double dot = 0.0;
        for (Map.Entry<K, Double> entry : vector1.entrySet()) {
            dot += entry.getValue() * vector2.getOrDefault(entry.getKey(), 0.0);
        }
        double norm1 = Math.sqrt(vector1.values().stream().mapToDouble(value -> value * value).sum());
        double norm2 = Math.sqrt(vector2.values().stream().mapToDouble(value -> value * value).sum());
        if (norm1 == 0 || norm2 == 0) {
            return 0;
        }
        return dot / (norm1 * norm2);
    }

    private double jaccardSimilarity(Set<Integer> set1, Set<Integer> set2) {
        if (set1.isEmpty() || set2.isEmpty()) {
            return 0;
        }
        Set<Integer> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);
        Set<Integer> union = new HashSet<>(set1);
        union.addAll(set2);
        return union.isEmpty() ? 0 : (double) intersection.size() / union.size();
    }

    private void addTopRatedFallback(List<Movie> allMovies, Set<Integer> interactedMovieIds, Map<Integer, Double> hybridScores, User user) {
        allMovies.stream()
                .filter(movie -> movie.getMovieId() != null)
                .filter(movie -> !interactedMovieIds.contains(movie.getMovieId()))
                .filter(movie -> matchesUserPreference(movie, user))
                .sorted(Comparator.comparing(this::ratingOf).reversed())
                .forEach(movie -> hybridScores.putIfAbsent(movie.getMovieId(), 0.35 + normalizeRating(movie.getRating()) * 0.5));
    }

    private boolean matchesUserPreference(Movie movie, User user) {
        if (movie == null || user == null) {
            return true;
        }

        List<String> preferredGenres = parseCsv(user.getPreferredGenres());
        if (!preferredGenres.isEmpty() && !preferredGenres.contains(movie.getType())) {
            return false;
        }

        Integer movieYear = releaseYear(movie);
        if (user.getStartYear() != null && (movieYear == null || movieYear < user.getStartYear())) {
            return false;
        }
        if (user.getEndYear() != null && (movieYear == null || movieYear > user.getEndYear())) {
            return false;
        }

        return true;
    }

    private Integer releaseYear(Movie movie) {
        if (movie.getReleaseTime() == null) {
            return null;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(movie.getReleaseTime());
        return calendar.get(Calendar.YEAR);
    }

    private List<String> parseCsv(String value) {
        if (value == null || value.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (String item : value.split(",")) {
            String normalized = item.trim();
            if (!normalized.isEmpty() && !result.contains(normalized)) {
                result.add(normalized);
            }
        }
        return result;
    }

    private List<Movie> scoreAndLimit(List<Movie> movies, Map<Integer, Double> scores, int limit) {
        return movies.stream()
                .sorted(Comparator.comparing(this::ratingOf).reversed())
                .limit(limit)
                .map(movie -> withRecommendationScore(movie, scores.getOrDefault(movie.getMovieId(), normalizeRating(movie.getRating()))))
                .collect(Collectors.toList());
    }

    private Movie withRecommendationScore(Movie movie, double score) {
        if (movie != null) {
            movie.setRecommendationScore(Math.round(score * 1000.0) / 1000.0);
        }
        return movie;
    }

    private double normalizeRating(Double rating) {
        if (rating == null || rating <= 0) {
            return 0;
        }
        return Math.min(1.0, rating / 10.0);
    }

    private double ratingOf(Movie movie) {
        return movie == null || movie.getRating() == null ? 0.0 : movie.getRating();
    }
}
