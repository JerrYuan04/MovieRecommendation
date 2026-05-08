package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.entity.Rating;
import com.movie.recommendation.entity.WatchHistory;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.RatingService;
import com.movie.recommendation.service.RecommendationService;
import com.movie.recommendation.service.WatchHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationServiceImpl implements RecommendationService {

    @Autowired
    private MovieService movieService;

    @Autowired
    private RatingService ratingService;

    @Autowired
    private WatchHistoryService watchHistoryService;

    @Override
    public List<Movie> getRecommendedMovies(Integer userId) {
        // 基于协同过滤的推荐
        List<Movie> collaborativeFilteringRecommendations = getCollaborativeFilteringRecommendations(userId);
        // 基于内容的推荐
        List<Movie> contentBasedRecommendations = getContentBasedRecommendations(userId);

        // 混合推荐结果，去重并限制数量
        Set<Movie> recommendedMovies = new LinkedHashSet<>();
        recommendedMovies.addAll(collaborativeFilteringRecommendations);
        recommendedMovies.addAll(contentBasedRecommendations);

        // 移除用户已经看过的电影
        List<WatchHistory> watchHistories = watchHistoryService.findByUserId(userId);
        Set<Integer> watchedMovieIds = watchHistories.stream()
                .map(WatchHistory::getMovieId)
                .collect(Collectors.toSet());

        List<Movie> finalRecommendations = recommendedMovies.stream()
                .filter(movie -> !watchedMovieIds.contains(movie.getMovieId()))
                .limit(10)
                .collect(Collectors.toList());

        return finalRecommendations;
    }

    // 基于协同过滤的推荐
    private List<Movie> getCollaborativeFilteringRecommendations(Integer userId) {
        // 获取当前用户的评分
        List<Rating> userRatings = ratingService.findByUserId(userId);
        if (userRatings.isEmpty()) {
            return Collections.emptyList();
        }

        // 获取所有电影
        List<Movie> allMovies = movieService.findAll();
        // 存储电影推荐分数
        Map<Integer, Double> movieScores = new HashMap<>();

        // 遍历所有电影，计算推荐分数
        for (Movie movie : allMovies) {
            // 如果用户已经看过该电影，跳过
            if (userRatings.stream().anyMatch(rating -> rating.getMovieId().equals(movie.getMovieId()))) {
                continue;
            }

            // 获取其他用户对该电影的评分
            List<Rating> movieRatings = ratingService.findByMovieId(movie.getMovieId());
            if (movieRatings.isEmpty()) {
                continue;
            }

            // 计算用户相似度和推荐分数
            double score = 0;
            double totalSimilarity = 0;

            for (Rating movieRating : movieRatings) {
                if (movieRating.getUserId().equals(userId)) {
                    continue;
                }

                // 计算当前用户与其他用户的相似度
                double similarity = calculateUserSimilarity(userId, movieRating.getUserId());
                if (similarity > 0) {
                    score += similarity * movieRating.getScore();
                    totalSimilarity += similarity;
                }
            }

            if (totalSimilarity > 0) {
                movieScores.put(movie.getMovieId(), score / totalSimilarity);
            }
        }

        // 按推荐分数排序，返回前5个
        return movieScores.entrySet().stream()
                .sorted(Map.Entry.<Integer, Double>comparingByValue().reversed())
                .limit(5)
                .map(entry -> movieService.findById(entry.getKey()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    // 基于内容的推荐
    private List<Movie> getContentBasedRecommendations(Integer userId) {
        // 获取用户的观影历史
        List<WatchHistory> watchHistories = watchHistoryService.findByUserId(userId);
        if (watchHistories.isEmpty()) {
            return Collections.emptyList();
        }

        // 获取用户看过的电影类型
        Set<String> watchedTypes = new HashSet<>();
        for (WatchHistory history : watchHistories) {
            Movie movie = movieService.findById(history.getMovieId());
            if (movie != null) {
                watchedTypes.add(movie.getType());
            }
        }

        // 获取所有电影
        List<Movie> allMovies = movieService.findAll();
        // 存储电影推荐分数
        Map<Integer, Double> movieScores = new HashMap<>();

        // 遍历所有电影，计算推荐分数
        for (Movie movie : allMovies) {
            // 如果用户已经看过该电影，跳过
            if (watchHistories.stream().anyMatch(history -> history.getMovieId().equals(movie.getMovieId()))) {
                continue;
            }

            // 基于类型的相似度
            double score = 0;
            if (watchedTypes.contains(movie.getType())) {
                score = 1.0;
            }

            if (score > 0) {
                movieScores.put(movie.getMovieId(), score);
            }
        }

        // 按推荐分数排序，返回前5个
        return movieScores.entrySet().stream()
                .sorted(Map.Entry.<Integer, Double>comparingByValue().reversed())
                .limit(5)
                .map(entry -> movieService.findById(entry.getKey()))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    // 计算两个用户之间的相似度（基于余弦相似度）
    private double calculateUserSimilarity(Integer userId1, Integer userId2) {
        List<Rating> ratings1 = ratingService.findByUserId(userId1);
        List<Rating> ratings2 = ratingService.findByUserId(userId2);

        if (ratings1.isEmpty() || ratings2.isEmpty()) {
            return 0;
        }

        // 找到两个用户共同评分的电影
        Map<Integer, Double> ratingsMap1 = new HashMap<>();
        for (Rating rating : ratings1) {
            ratingsMap1.put(rating.getMovieId(), rating.getScore());
        }

        double sumProduct = 0;
        double sumSquare1 = 0;
        double sumSquare2 = 0;

        for (Rating rating : ratings2) {
            if (ratingsMap1.containsKey(rating.getMovieId())) {
                double score1 = ratingsMap1.get(rating.getMovieId());
                double score2 = rating.getScore();
                sumProduct += score1 * score2;
                sumSquare1 += score1 * score1;
                sumSquare2 += score2 * score2;
            }
        }

        if (sumSquare1 == 0 || sumSquare2 == 0) {
            return 0;
        }

        return sumProduct / (Math.sqrt(sumSquare1) * Math.sqrt(sumSquare2));
    }
}