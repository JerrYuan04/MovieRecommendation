package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.service.MovieCrawlerService;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.TmdbApiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class MovieCrawlerServiceImpl implements MovieCrawlerService {

    private static final Logger logger = LoggerFactory.getLogger(MovieCrawlerServiceImpl.class);

    @Autowired
    private MovieService movieService;

    @Autowired
    private TmdbApiService tmdbApiService;

    @Value("${crawler.tmdb.popular-pages:3}")
    private int popularPages;

    private volatile String status = "Idle";
    private volatile int progress = 0;

    @Override
    public int crawlAndUpdateAllMovies() {
        status = "Running";
        progress = 0;

        logger.info("Starting TMDB crawler");
        int importedCount = importPopularMovies();

        List<Movie> allMovies = movieService.findAll();
        logger.info("Database contains {} movies after TMDB import", allMovies.size());

        AtomicInteger updatedCount = new AtomicInteger(0);
        for (int i = 0; i < allMovies.size(); i++) {
            Movie movie = allMovies.get(i);
            try {
                Movie apiMovie = null;
                if (movie.getTmdbId() != null) {
                    apiMovie = tmdbApiService.getMovieDetail(movie.getTmdbId());
                }
                if (apiMovie == null && movie.getTitle() != null) {
                    apiMovie = tmdbApiService.getMovieDetailByTitle(movie.getTitle());
                }

                if (apiMovie != null) {
                    enrichMovieFromApi(movie, apiMovie);
                    movieService.update(movie);
                    updatedCount.incrementAndGet();
                } else {
                    logger.warn("Unable to fetch TMDB data for movie: {}", movie.getTitle());
                }

                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                status = "Interrupted";
                break;
            } catch (Exception e) {
                logger.error("Failed to crawl movie {}: {}", movie.getTitle(), e.getMessage());
            }

            progress = 30 + ((i + 1) * 70) / Math.max(1, allMovies.size());
        }

        status = "Completed";
        int totalChanged = importedCount + updatedCount.get();
        logger.info("TMDB crawler completed. Imported {}, updated {}", importedCount, updatedCount.get());
        return totalChanged;
    }

    @Override
    public boolean crawlAndUpdateMovie(int movieId) {
        Movie movie = movieService.findById(movieId);
        if (movie == null) {
            logger.warn("Movie not found: {}", movieId);
            return false;
        }

        try {
            Movie apiMovie = null;
            if (movie.getTmdbId() != null) {
                apiMovie = tmdbApiService.getMovieDetail(movie.getTmdbId());
            }
            if (apiMovie == null && movie.getTitle() != null) {
                apiMovie = tmdbApiService.getMovieDetailByTitle(movie.getTitle());
            }

            if (apiMovie != null) {
                enrichMovieFromApi(movie, apiMovie);
                movieService.update(movie);
                return true;
            }
        } catch (Exception e) {
            logger.error("Failed to crawl movie {}: {}", movieId, e.getMessage());
        }

        return false;
    }

    @Override
    public String getStatus() {
        return String.format("Status: %s, Progress: %d%%", status, progress);
    }

    private int importPopularMovies() {
        int importedCount = 0;
        int pages = Math.max(1, popularPages);

        for (int page = 1; page <= pages; page++) {
            List<Movie> popularMovies = tmdbApiService.getPopularMovies(page);
            for (Movie apiMovie : popularMovies) {
                if (isExistingMovie(apiMovie)) {
                    continue;
                }
                movieService.insert(apiMovie);
                importedCount++;
            }
            progress = (page * 30) / pages;
        }

        logger.info("Imported {} popular movies from TMDB", importedCount);
        return importedCount;
    }

    private boolean isExistingMovie(Movie movie) {
        if (movie.getTmdbId() != null && movieService.findByTmdbId(movie.getTmdbId()) != null) {
            return true;
        }
        return movie.getTitle() != null && movieService.findByTitle(movie.getTitle()) != null;
    }

    private void enrichMovieFromApi(Movie target, Movie source) {
        if (source.getTmdbId() != null) {
            target.setTmdbId(source.getTmdbId());
        }
        if (source.getRating() != null) {
            target.setRating(source.getRating());
        }
        if (source.getIntro() != null && !source.getIntro().isEmpty()) {
            target.setIntro(source.getIntro());
        }
        if (source.getActors() != null && !source.getActors().isEmpty()) {
            target.setActors(source.getActors());
        }
        if (source.getDirectors() != null && !source.getDirectors().isEmpty()) {
            target.setDirectors(source.getDirectors());
        }
        if (source.getTags() != null && !source.getTags().isEmpty()) {
            target.setTags(source.getTags());
        }
        if (source.getPosterUrl() != null && !source.getPosterUrl().isEmpty()) {
            target.setPosterUrl(source.getPosterUrl());
        }
        if (source.getType() != null && !source.getType().isEmpty()) {
            target.setType(source.getType());
        }
        if (source.getReleaseTime() != null) {
            target.setReleaseTime(source.getReleaseTime());
        }
        if (source.getCountry() != null && !source.getCountry().isEmpty()) {
            target.setCountry(source.getCountry());
        }
    }
}
