package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.Collect;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CollectMapper {
    void insert(Collect collect);
    void delete(@Param("userId") Integer userId, @Param("movieId") Integer movieId);
    void deleteByUserId(@Param("userId") Integer userId);
    Collect findByUserAndMovie(@Param("userId") Integer userId, @Param("movieId") Integer movieId);
    List<Collect> findByUserId(@Param("userId") Integer userId);
    List<Collect> findAll();
}
