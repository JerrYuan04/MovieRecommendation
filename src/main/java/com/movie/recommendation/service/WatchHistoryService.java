package com.movie.recommendation.service;

import com.movie.recommendation.entity.WatchHistory;

import java.util.List;

public interface WatchHistoryService {
    void addWatchHistory(Integer userId, Integer movieId);
    List<WatchHistory> findByUserId(Integer userId);
    void deleteByIdAndUserId(Integer id, Integer userId);
    void deleteByUserId(Integer userId);
}
