package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.mapper.MovieMapper;
import com.movie.recommendation.service.MovieService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class MovieServiceImpl implements MovieService {

    @Autowired
    private MovieMapper movieMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void ensureMovieColumns() {
        ensureColumn("country", "VARCHAR(100)");
    }

    private void ensureColumn(String columnName, String definition) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'movie' AND COLUMN_NAME = ?",
                Integer.class,
                columnName);
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE movie ADD COLUMN " + columnName + " " + definition);
        }
    }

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
    public List<String> findAllCountries() {
        Set<String> countrySet = new LinkedHashSet<>();
        for (String value : movieMapper.findAllCountries()) {
            if (value == null) {
                continue;
            }
            for (String country : value.split(",")) {
                String normalized = country.trim();
                if (!normalized.isEmpty()) {
                    countrySet.add(normalized);
                }
            }
        }
        List<String> countries = new ArrayList<>(countrySet);
        countries.sort(String::compareTo);
        return countries;
    }

    @Override
    public List<Movie> findTopRated(int limit) {
        return movieMapper.findTopRated(limit);
    }
}
