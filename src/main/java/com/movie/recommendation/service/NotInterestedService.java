package com.movie.recommendation.service;

import com.movie.recommendation.entity.NotInterested;

import java.util.List;

public interface NotInterestedService {
    void markNotInterested(Integer userId, Integer movieId);
    void removeNotInterested(Integer userId, Integer movieId);
    boolean isNotInterested(Integer userId, Integer movieId);
    List<NotInterested> findByUserId(Integer userId);
}
