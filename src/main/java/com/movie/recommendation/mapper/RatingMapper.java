package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.Rating;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RatingMapper {
    void insert(Rating rating);
    void update(Rating rating);
    Rating findByUserAndMovie(@Param("userId") Integer userId, @Param("movieId") Integer movieId);
    List<Rating> findByUserId(@Param("userId") Integer userId);
    List<Rating> findByMovieId(@Param("movieId") Integer movieId);
    List<Rating> findAll();
}
