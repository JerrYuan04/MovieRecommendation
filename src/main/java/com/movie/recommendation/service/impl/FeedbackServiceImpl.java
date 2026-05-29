package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Feedback;
import com.movie.recommendation.mapper.FeedbackMapper;
import com.movie.recommendation.service.FeedbackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FeedbackServiceImpl implements FeedbackService {
    private static final String RESOLVED_STATUS = "\u5df2\u89e3\u51b3";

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
    public Feedback findLatestPendingByUserId(Integer userId) {
        return feedbackMapper.findLatestPendingByUserId(userId, RESOLVED_STATUS);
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
