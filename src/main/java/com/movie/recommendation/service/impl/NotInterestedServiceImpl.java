package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.NotInterested;
import com.movie.recommendation.mapper.NotInterestedMapper;
import com.movie.recommendation.service.NotInterestedService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotInterestedServiceImpl implements NotInterestedService {

    @Autowired
    private NotInterestedMapper notInterestedMapper;

    @Override
    public void markNotInterested(Integer userId, Integer movieId) {
        if (!isNotInterested(userId, movieId)) {
            NotInterested notInterested = new NotInterested();
            notInterested.setUserId(userId);
            notInterested.setMovieId(movieId);
            notInterestedMapper.insert(notInterested);
        }
    }

    @Override
    public void removeNotInterested(Integer userId, Integer movieId) {
        notInterestedMapper.delete(userId, movieId);
    }

    @Override
    public void clearByUserId(Integer userId) {
        notInterestedMapper.deleteByUserId(userId);
    }

    @Override
    public boolean isNotInterested(Integer userId, Integer movieId) {
        return notInterestedMapper.findByUserAndMovie(userId, movieId) != null;
    }

    @Override
    public List<NotInterested> findByUserId(Integer userId) {
        return notInterestedMapper.findByUserId(userId);
    }
}
