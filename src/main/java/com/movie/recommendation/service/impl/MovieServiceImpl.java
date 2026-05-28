package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.mapper.MovieMapper;
import com.movie.recommendation.service.MovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MovieServiceImpl implements MovieService {

    @Autowired
    private MovieMapper movieMapper;

    @Override
    public List<Movie> findAll() {
        return movieMapper.findAll();
    }

    @Override
    public Movie findById(int movieId) {
        return movieMapper.findById(movieId);
    }

    @Override
    public Movie findByTmdbId(int tmdbId) {
        return movieMapper.findByTmdbId(tmdbId);
    }

    @Override
    public Movie findByTitle(String title) {
        return movieMapper.findByTitle(title);
    }

    @Override
    public List<Movie> findByType(String type) {
        return movieMapper.findByType(type);
    }

    @Override
    public List<Movie> search(String keyword) {
        return movieMapper.search(keyword);
    }

    @Override
    public void insert(Movie movie) {
        movieMapper.insert(movie);
    }

    @Override
    public void update(Movie movie) {
        movieMapper.update(movie);
    }

    @Override
    public void delete(int movieId) {
        movieMapper.delete(movieId);
    }

    @Override
    public List<Movie> findByIds(List<Integer> ids) {
        return movieMapper.findByIds(ids);
    }

    @Override
    public List<String> findAllTypes() {
        List<String> types = movieMapper.findAllTypes();
        // 排序类型列表，确保"其他"分类在"音乐"后面
        types.sort((a, b) -> {
            if ("其他".equals(a)) return 1;
            if ("其他".equals(b)) return -1;
            if ("音乐".equals(a)) return -1;
            if ("音乐".equals(b)) return 1;
            return a.compareTo(b);
        });
        return types;
    }

    @Override
    public List<Movie> findTopRated(int limit) {
        return movieMapper.findTopRated(limit);
    }
}
