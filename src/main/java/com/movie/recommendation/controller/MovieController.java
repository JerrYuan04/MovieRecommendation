package com.movie.recommendation.controller;

import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.entity.RecommendedMovie;
import com.movie.recommendation.entity.User;
import com.movie.recommendation.service.CollectService;
import com.movie.recommendation.service.CommentService;
import com.movie.recommendation.service.MovieEnrichmentService;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.NotInterestedService;
import com.movie.recommendation.service.RatingService;
import com.movie.recommendation.service.RecommendationService;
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
import java.util.List;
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
    private MovieEnrichmentService movieEnrichmentService;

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

        movieEnrichmentService.enrichMovieIfNeeded(movie);

        User user = (User) session.getAttribute("user");
        boolean isCollected = false;
        boolean isNotInterested = false;
        if (user != null) {
            watchHistoryService.addWatchHistory(user.getUserId(), movieId);
            isCollected = collectService.isCollected(user.getUserId(), movieId);
            isNotInterested = notInterestedService.isNotInterested(user.getUserId(), movieId);
        }

        double score = ratingService.getMovieScore(movieId);

        model.addAttribute("comments", commentService.getCommentsByMovieId(movieId));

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
