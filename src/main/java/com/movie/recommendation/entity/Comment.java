package com.movie.recommendation.entity;

import lombok.Data;
import java.util.Date;

@Data
public class Comment {
    private Integer commentId;
    private Integer userId;
    private Integer movieId;
    private String content;
    private Date createTime;
    private Integer likes;
    private Integer parentId; // 父评论ID，用于回复功能
}
