package com.movie.recommendation.entity;

import lombok.Data;

@Data
public class Rating {
    private Integer id;
    private Integer userId;
    private Integer movieId;
    private Double score;
}