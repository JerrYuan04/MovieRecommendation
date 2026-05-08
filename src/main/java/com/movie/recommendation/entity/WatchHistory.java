package com.movie.recommendation.entity;

import lombok.Data;
import java.util.Date;

@Data
public class WatchHistory {
    private Integer id;
    private Integer userId;
    private Integer movieId;
    private Date watchTime;
}