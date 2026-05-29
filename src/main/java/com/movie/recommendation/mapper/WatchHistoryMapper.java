package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.WatchHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WatchHistoryMapper {
    void insert(WatchHistory watchHistory);
    List<WatchHistory> findByUserId(@Param("userId") Integer userId);
    void deleteByIdAndUserId(@Param("id") Integer id, @Param("userId") Integer userId);
    void deleteByUserId(@Param("userId") Integer userId);
}
