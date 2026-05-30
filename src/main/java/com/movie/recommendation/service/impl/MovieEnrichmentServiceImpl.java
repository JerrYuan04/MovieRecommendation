package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.service.MovieEnrichmentService;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.TmdbApiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MovieEnrichmentServiceImpl implements MovieEnrichmentService {

    private static final Logger logger = LoggerFactory.getLogger(MovieEnrichmentServiceImpl.class);
    private static final long RETRY_INTERVAL_MILLIS = 30L * 60L * 1000L;

    private final MovieService movieService;
    private final TmdbApiService tmdbApiService;
    private final Map<Integer, Long> lastAttemptAt = new ConcurrentHashMap<>();
    private final Map<Integer, Boolean> inProgress = new ConcurrentHashMap<>();

    public MovieEnrichmentServiceImpl(MovieService movieService, TmdbApiService tmdbApiService) {
        this.movieService = movieService;
        this.tmdbApiService = tmdbApiService;
    }

    @Async
    @Override
    public void enrichMovieIfNeeded(Movie movie) {
        if (movie == null || movie.getMovieId() == null || !needsTmdbEnrichment(movie)) {
            return;
        }

        Integer movieId = movie.getMovieId();
        if (isRecentlyAttempted(movieId) || inProgress.putIfAbsent(movieId, true) != null) {
            return;
        }

        try {
            lastAttemptAt.put(movieId, System.currentTimeMillis());
            Movie latestMovie = movieService.findById(movieId);
            if (latestMovie == null || !needsTmdbEnrichment(latestMovie)) {
                return;
            }

            Movie apiMovie = null;
            if (latestMovie.getTmdbId() != null) {
                apiMovie = tmdbApiService.getMovieDetail(latestMovie.getTmdbId());
            }
            if (apiMovie == null) {
                apiMovie = tmdbApiService.getMovieDetailByTitle(latestMovie.getTitle());
            }
            if (apiMovie == null) {
                return;
            }

            enrichMovieInfo(latestMovie, apiMovie);
            movieService.update(latestMovie);
            logger.info("Async TMDB enrichment completed for movieId={}", movieId);
        } catch (Exception e) {
            logger.warn("Async TMDB enrichment failed for movieId={}: {}", movieId, e.getMessage());
        } finally {
            inProgress.remove(movieId);
        }
    }

    private boolean isRecentlyAttempted(Integer movieId) {
        Long lastAttempt = lastAttemptAt.get(movieId);
        return lastAttempt != null && System.currentTimeMillis() - lastAttempt < RETRY_INTERVAL_MILLIS;
    }

    private void enrichMovieInfo(Movie target, Movie source) {
        if (source.getTmdbId() != null) {
            target.setTmdbId(source.getTmdbId());
        }
        if (isBlank(target.getActors())) {
            target.setActors(source.getActors());
        }
        if (isBlank(target.getDirectors())) {
            target.setDirectors(source.getDirectors());
        }
        if (isBlank(target.getTags())) {
            target.setTags(source.getTags());
        }
        if (isBlank(target.getPosterUrl())) {
            target.setPosterUrl(source.getPosterUrl());
        }
        if (isBlank(target.getIntro())) {
            target.setIntro(source.getIntro());
        }
        if (target.getRating() == null || target.getRating() <= 0) {
            target.setRating(source.getRating());
        }
        if (target.getReleaseTime() == null) {
            target.setReleaseTime(source.getReleaseTime());
        }
        if (isBlank(target.getCountry())) {
            target.setCountry(source.getCountry());
        }
    }

    private boolean needsTmdbEnrichment(Movie movie) {
        return isBlank(movie.getPosterUrl())
                || isBlank(movie.getIntro())
                || isBlank(movie.getCountry())
                || movie.getRating() == null
                || movie.getRating() <= 0;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
