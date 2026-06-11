package com.movie.recommendation.controller;

import com.movie.recommendation.entity.Comment;
import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.entity.RecommendedMovie;
import com.movie.recommendation.entity.User;
import com.movie.recommendation.service.CollectService;
import com.movie.recommendation.service.CommentService;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.NotInterestedService;
import com.movie.recommendation.service.RatingService;
import com.movie.recommendation.service.RecommendationService;
import com.movie.recommendation.service.TmdbApiService;
import com.movie.recommendation.service.WatchHistoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/movie")
public class MovieController {

    @Autowired
    private MovieService movieService;

    @Autowired
    private RatingService ratingService;

    @Autowired
    private WatchHistoryService watchHistoryService;

    @Autowired
    private CollectService collectService;

    @Autowired
    private TmdbApiService tmdbApiService;

    @Autowired
    private CommentService commentService;

    @Autowired
    private RecommendationService recommendationService;

    @Autowired
    private NotInterestedService notInterestedService;

    @GetMapping("/list")
    public String list(Model model) {
        model.addAttribute("movies", movieService.findAll());
        model.addAttribute("movieTypes", movieService.findAllTypes());
        return "movie/list";
    }

    @GetMapping("/detail/{movieId}")
    public String detail(@PathVariable Integer movieId, HttpSession session, Model model) {
        Movie movie = movieService.findById(movieId);

        if (movie == null) {
            model.addAttribute("errorMessage", "未找到该影片");
            model.addAttribute("movieTypes", movieService.findAllTypes());
            return "error";
        }

        Movie apiMovie = null;
        if (needsTmdbEnrichment(movie) && movie.getTmdbId() != null) {
            apiMovie = tmdbApiService.getMovieDetail(movie.getTmdbId());
        }

        if (apiMovie == null && needsTmdbEnrichment(movie)) {
            apiMovie = tmdbApiService.getMovieDetailByTitle(movie.getTitle());
        }

        if (apiMovie != null) {
            enrichMovieInfo(movie, apiMovie);
            movie.setTmdbId(apiMovie.getTmdbId());
        }

        User user = (User) session.getAttribute("user");
        boolean isCollected = false;
        boolean isNotInterested = false;
        if (user != null) {
            watchHistoryService.addWatchHistory(user.getUserId(), movieId);
            isCollected = collectService.isCollected(user.getUserId(), movieId);
            isNotInterested = notInterestedService.isNotInterested(user.getUserId(), movieId);
        }

        double score = ratingService.getMovieScore(movieId);

        List<Comment> comments = commentService.getCommentsByMovieId(movieId);
        Map<Integer, List<Comment>> repliesByComment = new HashMap<>();
        for (Comment comment : comments) {
            repliesByComment.put(comment.getCommentId(), commentService.getRepliesByParentId(comment.getCommentId()));
        }
        model.addAttribute("comments", comments);
        model.addAttribute("repliesByComment", repliesByComment);

        List<RecommendedMovie> recommendedMovies = new ArrayList<>();
        if (user != null) {
            List<Movie> recMovies = recommendationService.getRecommendedMovies(user.getUserId());
            for (Movie recMovie : recMovies) {
                recommendedMovies.add(new RecommendedMovie(recMovie, "基于您的观影偏好"));
            }
        }
        model.addAttribute("recommendedMovies", recommendedMovies);

        model.addAttribute("movie", movie);
        model.addAttribute("score", score);
        model.addAttribute("isCollected", isCollected);
        model.addAttribute("isNotInterested", isNotInterested);
        model.addAttribute("movieTags", splitTags(movie.getTags()));
        model.addAttribute("movieTypes", movieService.findAllTypes());
        return "movie/detail";
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.trim().isEmpty()) {
            return new ArrayList<>();
        }
        return Arrays.stream(tags.split("[,，、\\s]+"))
                .filter(tag -> tag != null && !tag.trim().isEmpty())
                .collect(Collectors.toList());
    }

    private void enrichMovieInfo(Movie target, Movie source) {
        if (target.getActors() == null || target.getActors().isEmpty()) {
            target.setActors(source.getActors());
        }
        if (target.getDirectors() == null || target.getDirectors().isEmpty()) {
            target.setDirectors(source.getDirectors());
        }
        if (target.getTags() == null || target.getTags().isEmpty()) {
            target.setTags(source.getTags());
        }
        if (target.getPosterUrl() == null || target.getPosterUrl().isEmpty()) {
            target.setPosterUrl(source.getPosterUrl());
        }
        if (target.getIntro() == null || target.getIntro().isEmpty()) {
            target.setIntro(source.getIntro());
        }
        if (target.getRating() == null) {
            target.setRating(source.getRating());
        }
        if (target.getReleaseTime() == null) {
            target.setReleaseTime(source.getReleaseTime());
        }
        if (target.getCountry() == null || target.getCountry().isEmpty()) {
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

    @GetMapping("/type/{type}")
    public String type(@PathVariable String type, Model model) {
        model.addAttribute("movies", movieService.findByType(type));
        model.addAttribute("type", type);
        model.addAttribute("movieTypes", movieService.findAllTypes());
        return "movie/list";
    }

    @GetMapping("/search")
    public String search(@RequestParam String keyword, Model model) {
        model.addAttribute("movies", movieService.search(keyword));
        model.addAttribute("keyword", keyword);
        model.addAttribute("movieTypes", movieService.findAllTypes());
        return "movie/list";
    }

    @PostMapping("/rate")
    public String rate(@RequestParam Integer movieId, @RequestParam Double score, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            ratingService.rateMovie(user.getUserId(), movieId, score);
        }
        return "redirect:/movie/detail/" + movieId + "?rateSuccess=true";
    }

    @PostMapping("/collect")
    public String collect(@RequestParam Integer movieId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            collectService.collectMovie(user.getUserId(), movieId);
        }
        return "redirect:/movie/detail/" + movieId;
    }

    @PostMapping("/notInterested")
    public String notInterested(@RequestParam Integer movieId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            collectService.cancelCollect(user.getUserId(), movieId);
            notInterestedService.markNotInterested(user.getUserId(), movieId);
        }
        return "redirect:/movie/detail/" + movieId;
    }

    @PostMapping("/cancelCollect")
    public String cancelCollect(@RequestParam Integer movieId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            collectService.cancelCollect(user.getUserId(), movieId);
        }
        return "redirect:/movie/detail/" + movieId;
    }
}
