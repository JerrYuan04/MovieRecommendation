package com.movie.recommendation.service;

import com.movie.recommendation.entity.Movie;

public interface MovieCrawlerService {
    /**
     * 爬取并更新所有电影的详细信息
     * @return 更新成功的电影数量
     */
    int crawlAndUpdateAllMovies();
    
    /**
     * 爬取并更新指定电影的详细信息
     * @param movieId 电影ID
     * @return 是否更新成功
     */
    boolean crawlAndUpdateMovie(int movieId);
    
    /**
     * 获取爬取状态信息
     * @return 状态消息
     */
    String getStatus();
}
