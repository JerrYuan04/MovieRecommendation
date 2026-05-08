package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Feedback;
import com.movie.recommendation.mapper.FeedbackMapper;
import com.movie.recommendation.service.FeedbackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FeedbackServiceImpl implements FeedbackService {

    @Autowired
    private FeedbackMapper feedbackMapper;

    @Override
    public void submit(Feedback feedback) {
        feedbackMapper.insert(feedback);
    }

    @Override
    public List<Feedback> findAll() {
        return feedbackMapper.findAll();
    }

    @Override
    public Feedback findById(Integer feedbackId) {
        return feedbackMapper.findById(feedbackId);
    }

    @Override
    public void update(Feedback feedback) {
        feedbackMapper.update(feedback);
    }

    @Override
    public void updateStatus(Integer feedbackId, String status) {
        feedbackMapper.updateStatus(feedbackId, status);
    }
}