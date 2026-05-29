package com.movie.recommendation.service;

import com.movie.recommendation.entity.Feedback;
import java.util.List;

public interface FeedbackService {
    void submit(Feedback feedback);
    List<Feedback> findAll();
    Feedback findById(Integer feedbackId);
    Feedback findLatestPendingByUserId(Integer userId);
    void update(Feedback feedback);
    void updateStatus(Integer feedbackId, String status);
}
