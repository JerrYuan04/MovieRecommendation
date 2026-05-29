package com.movie.recommendation.service;

import com.movie.recommendation.entity.Movie;

import java.util.List;

public interface MovieService {
    List<Movie> findAll();
    Movie findById(int movieId);
    Movie findByTmdbId(int tmdbId);
    Movie findByTitle(String title);
    List<Movie> findByType(String type);
    List<Movie> search(String keyword);
    void insert(Movie movie);
    void update(Movie movie);
    void delete(int movieId);
    List<Movie> findByIds(List<Integer> ids);
    List<String> findAllTypes();
    List<String> findAllCountries();
    List<Movie> findTopRated(int limit);
}
