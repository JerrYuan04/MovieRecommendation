package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Rating;
import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.mapper.RatingMapper;
import com.movie.recommendation.mapper.MovieMapper;
import com.movie.recommendation.service.RatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RatingServiceImpl implements RatingService {

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private MovieMapper movieMapper;

    @Override
    public void rateMovie(Integer userId, Integer movieId, Double score) {
        Rating existingRating = ratingMapper.findByUserAndMovie(userId, movieId);
        if (existingRating != null) {
            existingRating.setScore(score);
            ratingMapper.update(existingRating);
        } else {
            Rating rating = new Rating();
            rating.setUserId(userId);
            rating.setMovieId(movieId);
            rating.setScore(score);
            ratingMapper.insert(rating);
        }
    }

    @Override
    public Double getMovieScore(Integer movieId) {
        // 首先检查 movie 表中的 rating 列
        Movie movie = movieMapper.findById(movieId);
        if (movie != null && movie.getRating() > 0) {
            return movie.getRating();
        }
        
        // 如果 movie 表中没有评分，再计算 rating 表中的评分平均值
        List<Rating> ratings = ratingMapper.findByMovieId(movieId);
        if (ratings.isEmpty()) {
            return 0.0;
        }
        double sum = 0;
        for (Rating rating : ratings) {
            sum += rating.getScore();
        }
        return sum / ratings.size();
    }

    @Override
    public List<Rating> findByUserId(Integer userId) {
        return ratingMapper.findByUserId(userId);
    }

    @Override
    public List<Rating> findByMovieId(Integer movieId) {
        return ratingMapper.findByMovieId(movieId);
    }

    @Override
    public List<Rating> findAll() {
        return ratingMapper.findAll();
    }
}
