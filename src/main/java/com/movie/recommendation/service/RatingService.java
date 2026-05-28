package com.movie.recommendation.service;

import com.movie.recommendation.entity.Rating;

import java.util.List;

public interface RatingService {
    void rateMovie(Integer userId, Integer movieId, Double score);
    Double getMovieScore(Integer movieId);
    List<Rating> findByUserId(Integer userId);
    List<Rating> findByMovieId(Integer movieId);
    List<Rating> findAll();
}
