package com.movie.recommendation.service;

import com.movie.recommendation.entity.Movie;

public interface MovieEnrichmentService {
    void enrichMovieIfNeeded(Movie movie);
}
