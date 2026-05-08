package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {
    User findByUsername(@Param("username") String username);
    User findById(@Param("userId") Integer userId);
    void insert(User user);
    List<User> findAll();
    void update(User user);
    void updateAvatar(User user);
    void delete(@Param("userId") Integer userId);
}