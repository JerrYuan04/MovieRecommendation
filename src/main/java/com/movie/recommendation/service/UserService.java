package com.movie.recommendation.service;

import com.movie.recommendation.entity.User;

import java.util.List;

public interface UserService {
    User login(String username, String password);
    void register(User user);
    User findById(Integer userId);
    User findByUsername(String username);
    List<User> findAll();
    void update(User user);
    void updateAvatar(Integer userId, String avatar);
    void delete(Integer userId);
}