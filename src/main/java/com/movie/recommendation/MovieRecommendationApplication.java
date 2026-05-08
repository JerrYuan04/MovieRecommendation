package com.movie.recommendation;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.movie.recommendation.mapper")
public class MovieRecommendationApplication {
    public static void main(String[] args) {
        SpringApplication.run(MovieRecommendationApplication.class, args);
    }
}