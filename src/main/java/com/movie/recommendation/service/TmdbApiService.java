package com.movie.recommendation.service;

import com.movie.recommendation.entity.Movie;

import java.util.List;

public interface TmdbApiService {
    Movie getMovieDetail(int tmdbId);
    Movie getMovieDetailByTitle(String title);
    List<Movie> getPopularMovies(int page);
}
