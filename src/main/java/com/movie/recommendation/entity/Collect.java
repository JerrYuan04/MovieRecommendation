package com.movie.recommendation.entity;

import lombok.Data;
import java.util.Date;

@Data
public class Collect {
    private Integer id;
    private Integer userId;
    private Integer movieId;
    private Date createTime;
}