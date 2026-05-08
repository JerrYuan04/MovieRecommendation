package com.movie.recommendation.controller;

import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.entity.User;
import com.movie.recommendation.service.CollectService;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.RatingService;
import com.movie.recommendation.service.WatchHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.http.HttpSession;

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

    @GetMapping("/list")
    public String list(Model model) {
        model.addAttribute("movies", movieService.findAll());
        return "movie/list";
    }

    @GetMapping("/detail/{movieId}")
    public String detail(@PathVariable Integer movieId, HttpSession session, Model model) {
        Movie movie = movieService.findById(movieId);
        if (movie == null) {
            return "error";
        }

        // 记录观影历史
        User user = (User) session.getAttribute("user");
        if (user != null) {
            watchHistoryService.addWatchHistory(user.getUserId(), movieId);
            // 检查是否已收藏
            model.addAttribute("isCollected", collectService.isCollected(user.getUserId(), movieId));
        }

        // 获取电影评分
        double score = ratingService.getMovieScore(movieId);
        model.addAttribute("movie", movie);
        model.addAttribute("score", score);
        return "movie/detail";
    }

    @GetMapping("/type/{type}")
    public String type(@PathVariable String type, Model model) {
        model.addAttribute("movies", movieService.findByType(type));
        model.addAttribute("type", type);
        return "movie/list";
    }

    @GetMapping("/search")
    public String search(@RequestParam String keyword, Model model) {
        model.addAttribute("movies", movieService.search(keyword));
        model.addAttribute("keyword", keyword);
        return "movie/list";
    }

    @PostMapping("/rate")
    public String rate(@RequestParam Integer movieId, @RequestParam Double score, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            ratingService.rateMovie(user.getUserId(), movieId, score);
        }
        return "redirect:/movie/detail/" + movieId;
    }

    @PostMapping("/collect")
    public String collect(@RequestParam Integer movieId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            collectService.collectMovie(user.getUserId(), movieId);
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
