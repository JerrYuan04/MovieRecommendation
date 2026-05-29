package com.movie.recommendation.service;

import com.movie.recommendation.entity.Collect;

import java.util.List;

public interface CollectService {
    void collectMovie(Integer userId, Integer movieId);
    void cancelCollect(Integer userId, Integer movieId);
    void clearByUserId(Integer userId);
    boolean isCollected(Integer userId, Integer movieId);
    List<Collect> findByUserId(Integer userId);
    List<Collect> findAll();
}
