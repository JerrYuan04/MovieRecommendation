package com.movie.recommendation.service;

import com.movie.recommendation.entity.User;

import java.util.List;

public interface UserService {
    User login(String username, String password);
    void register(User user);
    User findById(Integer userId);
    User findByUsername(String username);
    User findByLoginIdentifier(String identifier);
    List<User> findAll();
    void update(User user);
    void updateBasicProfile(User user);
    void updateAvatar(Integer userId, String avatar);
    void updatePreferences(User user);
    void updatePassword(Integer userId, String password);
    void delete(Integer userId);
}
