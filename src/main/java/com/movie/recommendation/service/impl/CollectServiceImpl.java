package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Collect;
import com.movie.recommendation.mapper.CollectMapper;
import com.movie.recommendation.service.CollectService;
import com.movie.recommendation.service.NotInterestedService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CollectServiceImpl implements CollectService {

    @Autowired
    private CollectMapper collectMapper;

    @Autowired
    private NotInterestedService notInterestedService;

    @Override
    public void collectMovie(Integer userId, Integer movieId) {
        if (!isCollected(userId, movieId)) {
            Collect collect = new Collect();
            collect.setUserId(userId);
            collect.setMovieId(movieId);
            collectMapper.insert(collect);
        }
        notInterestedService.removeNotInterested(userId, movieId);
    }

    @Override
    public void cancelCollect(Integer userId, Integer movieId) {
        collectMapper.delete(userId, movieId);
    }

    @Override
    public void clearByUserId(Integer userId) {
        collectMapper.deleteByUserId(userId);
    }

    @Override
    public boolean isCollected(Integer userId, Integer movieId) {
        Collect collect = collectMapper.findByUserAndMovie(userId, movieId);
        return collect != null;
    }

    @Override
    public List<Collect> findByUserId(Integer userId) {
        return collectMapper.findByUserId(userId);
    }

    @Override
    public List<Collect> findAll() {
        return collectMapper.findAll();
    }
}
