package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {
    User findByUsername(@Param("username") String username);
    User findByLoginIdentifier(@Param("identifier") String identifier);
    User findById(@Param("userId") Integer userId);
    void insert(User user);
    List<User> findAll();
    void update(User user);
    void updateBasicProfile(User user);
    void updateAvatar(User user);
    void updatePreferences(User user);
    void updatePassword(@Param("userId") Integer userId, @Param("password") String password);
    void delete(@Param("userId") Integer userId);
}
