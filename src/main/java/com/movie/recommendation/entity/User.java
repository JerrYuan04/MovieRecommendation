package com.movie.recommendation.entity;

import lombok.Data;
import java.util.Date;

@Data
public class User {
    private Integer userId;
    private String username;
    private String password;
    private String nickname;
    private String phone;
    private String email;
    private String avatar;
    private String preferredGenres;
    private Integer startYear;
    private Integer endYear;
    private String preferredRegions;
    private Date createTime;

    public String getDisplayName() {
        return nickname == null || nickname.trim().isEmpty() ? username : nickname;
    }
}
