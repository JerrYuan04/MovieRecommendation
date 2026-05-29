package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.Feedback;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface FeedbackMapper {
    void insert(Feedback feedback);
    List<Feedback> findAll();
    Feedback findById(Integer feedbackId);
    Feedback findLatestPendingByUserId(@Param("userId") Integer userId, @Param("resolvedStatus") String resolvedStatus);
    void update(Feedback feedback);
    void updateStatus(@Param("feedbackId") Integer feedbackId, @Param("status") String status);
}
