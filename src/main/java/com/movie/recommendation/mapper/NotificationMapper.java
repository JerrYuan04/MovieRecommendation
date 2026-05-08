package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.Notification;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface NotificationMapper {
    void insert(Notification notification);
    List<Notification> findByUserId(@Param("userId") Integer userId);
    void markAsRead(@Param("notificationId") Integer notificationId);
    void markAllAsRead(@Param("userId") Integer userId);
    void markSelectedAsRead(@Param("notificationIds") List<Integer> notificationIds, @Param("userId") Integer userId);
    void deleteSelected(@Param("notificationIds") List<Integer> notificationIds, @Param("userId") Integer userId);
    void deleteAll(@Param("userId") Integer userId);
    int countUnreadByUserId(@Param("userId") Integer userId);
    Notification findById(@Param("notificationId") Integer notificationId);
}