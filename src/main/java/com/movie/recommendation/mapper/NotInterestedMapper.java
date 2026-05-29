package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.NotInterested;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NotInterestedMapper {
    void insert(NotInterested notInterested);
    void delete(@Param("userId") Integer userId, @Param("movieId") Integer movieId);
    void deleteByUserId(@Param("userId") Integer userId);
    NotInterested findByUserAndMovie(@Param("userId") Integer userId, @Param("movieId") Integer movieId);
    List<NotInterested> findByUserId(@Param("userId") Integer userId);
}
