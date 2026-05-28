package com.movie.recommendation.controller;

import com.movie.recommendation.entity.User;
import com.movie.recommendation.service.MovieService;
import com.movie.recommendation.service.RecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpSession;

@Controller
public class RecommendationController {

    @Autowired
    private RecommendationService recommendationService;

    @Autowired
    private MovieService movieService;

    @GetMapping("/")
    public String index(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            model.addAttribute("recommendedMovies", recommendationService.getRecommendedMovies(user.getUserId()));
        } else {
            model.addAttribute("recommendedMovies", movieService.findTopRated(10));
        }
        model.addAttribute("movieTypes", movieService.findAllTypes());
        model.addAttribute("topRatedMovies", movieService.findTopRated(10));
        return "index";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("movieTypes", movieService.findAllTypes());
        return "about";
    }
}
