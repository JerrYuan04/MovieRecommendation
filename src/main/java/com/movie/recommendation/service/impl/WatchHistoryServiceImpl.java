package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.WatchHistory;
import com.movie.recommendation.mapper.WatchHistoryMapper;
import com.movie.recommendation.service.WatchHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WatchHistoryServiceImpl implements WatchHistoryService {

    @Autowired
    private WatchHistoryMapper watchHistoryMapper;

    @Override
    public void addWatchHistory(Integer userId, Integer movieId) {
        WatchHistory watchHistory = new WatchHistory();
        watchHistory.setUserId(userId);
        watchHistory.setMovieId(movieId);
        watchHistoryMapper.insert(watchHistory);
    }

    @Override
    public List<WatchHistory> findByUserId(Integer userId) {
        return watchHistoryMapper.findByUserId(userId);
    }

    @Override
    public void deleteByIdAndUserId(Integer id, Integer userId) {
        watchHistoryMapper.deleteByIdAndUserId(id, userId);
    }

    @Override
    public void deleteByUserId(Integer userId) {
        watchHistoryMapper.deleteByUserId(userId);
    }
}
