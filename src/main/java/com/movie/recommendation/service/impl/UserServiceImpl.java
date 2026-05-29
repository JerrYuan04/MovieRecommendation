package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.User;
import com.movie.recommendation.mapper.UserMapper;
import com.movie.recommendation.service.UserService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void ensureProfileColumns() {
        ensureColumn("nickname", "VARCHAR(50)");
        ensureColumn("phone", "VARCHAR(20)");
        ensureColumn("email", "VARCHAR(100)");
        ensureColumn("avatar", "LONGTEXT");
        ensureColumn("preferred_genres", "VARCHAR(255)");
        ensureColumn("start_year", "INT");
        ensureColumn("end_year", "INT");
        ensureColumn("preferred_regions", "VARCHAR(255)");
    }

    private void ensureColumn(String columnName, String definition) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user' AND COLUMN_NAME = ?",
                Integer.class,
                columnName);
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE user ADD COLUMN " + columnName + " " + definition);
        }
    }

    @Override
    public User login(String username, String password) {
        User user = userMapper.findByLoginIdentifier(username);
        if (user != null && user.getPassword().equals(password)) {
            return user;
        }
        return null;
    }

    @Override
    public void register(User user) {
        userMapper.insert(user);
    }

    @Override
    public User findById(Integer userId) {
        return userMapper.findById(userId);
    }

    @Override
    public User findByUsername(String username) {
        return userMapper.findByUsername(username);
    }

    @Override
    public User findByLoginIdentifier(String identifier) {
        return userMapper.findByLoginIdentifier(identifier);
    }

    @Override
    public List<User> findAll() {
        return userMapper.findAll();
    }

    @Override
    public void update(User user) {
        userMapper.update(user);
    }

    @Override
    public void updateBasicProfile(User user) {
        userMapper.updateBasicProfile(user);
    }

    @Override
    public void updateAvatar(Integer userId, String avatar) {
        User user = new User();
        user.setUserId(userId);
        user.setAvatar(avatar);
        userMapper.updateAvatar(user);
    }

    @Override
    public void updatePreferences(User user) {
        userMapper.updatePreferences(user);
    }

    @Override
    public void updatePassword(Integer userId, String password) {
        userMapper.updatePassword(userId, password);
    }

    @Override
    @Transactional
    public void delete(Integer userId) {
        deleteByUserIdIfTableExists("feedback", userId);
        deleteByUserIdIfTableExists("notification", userId);
        deleteByUserIdIfTableExists("comment", userId);
        deleteByUserIdIfTableExists("rating", userId);
        deleteByUserIdIfTableExists("watch_history", userId);
        deleteByUserIdIfTableExists("collect", userId);
        deleteByUserIdIfTableExists("not_interested", userId);
        userMapper.delete(userId);
    }

    private void deleteByUserIdIfTableExists(String tableName, Integer userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                Integer.class,
                tableName);
        if (count != null && count > 0) {
            jdbcTemplate.update("DELETE FROM " + tableName + " WHERE user_id = ?", userId);
        }
    }
}
