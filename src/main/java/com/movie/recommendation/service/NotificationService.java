package com.movie.recommendation.service;

import com.movie.recommendation.entity.Notification;
import java.util.List;

public interface NotificationService {
    void send(Notification notification);
    List<Notification> findByUserId(Integer userId);
    void markAsRead(Integer notificationId);
    void markAllAsRead(Integer userId);
    void markSelectedAsRead(List<Integer> notificationIds, Integer userId);
    void deleteSelected(List<Integer> notificationIds, Integer userId);
    void deleteAll(Integer userId);
    int countUnreadByUserId(Integer userId);
    Notification findById(Integer notificationId);
}