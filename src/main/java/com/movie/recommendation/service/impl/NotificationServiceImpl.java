package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Notification;
import com.movie.recommendation.mapper.NotificationMapper;
import com.movie.recommendation.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired
    private NotificationMapper notificationMapper;

    @Override
    public void send(Notification notification) {
        // 设置通知的创建时间
        if (notification.getCreateTime() == null) {
            notification.setCreateTime(new Date());
        }
        notificationMapper.insert(notification);
    }

    @Override
    public List<Notification> findByUserId(Integer userId) {
        return notificationMapper.findByUserId(userId);
    }

    @Override
    public void markAsRead(Integer notificationId) {
        notificationMapper.markAsRead(notificationId);
    }

    @Override
    public int countUnreadByUserId(Integer userId) {
        return notificationMapper.countUnreadByUserId(userId);
    }

    @Override
    public Notification findById(Integer notificationId) {
        return notificationMapper.findById(notificationId);
    }
    
    @Override
    public void markAllAsRead(Integer userId) {
        notificationMapper.markAllAsRead(userId);
    }
    
    @Override
    public void markSelectedAsRead(List<Integer> notificationIds, Integer userId) {
        notificationMapper.markSelectedAsRead(notificationIds, userId);
    }
    
    @Override
    public void deleteSelected(List<Integer> notificationIds, Integer userId) {
        notificationMapper.deleteSelected(notificationIds, userId);
    }
    
    @Override
    public void deleteAll(Integer userId) {
        notificationMapper.deleteAll(userId);
    }
}