package com.movie.recommendation.service;

import com.movie.recommendation.entity.Movie;

import java.util.List;

public interface RecommendationService {
    List<Movie> getRecommendedMovies(Integer userId);
}