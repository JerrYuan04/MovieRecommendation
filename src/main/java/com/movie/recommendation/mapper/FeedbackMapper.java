package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.Feedback;
import java.util.List;

public interface FeedbackMapper {
    void insert(Feedback feedback);
    List<Feedback> findAll();
    Feedback findById(Integer feedbackId);
    void update(Feedback feedback);
    void updateStatus(Integer feedbackId, String status);
}