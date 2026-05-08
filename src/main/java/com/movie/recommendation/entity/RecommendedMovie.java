package com.movie.recommendation.entity;

public class RecommendedMovie {
    private Movie movie;
    private String reason;

    public RecommendedMovie(Movie movie, String reason) {
        this.movie = movie;
        this.reason = reason;
    }

    public Movie getMovie() {
        return movie;
    }

    public void setMovie(Movie movie) {
        this.movie = movie;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}