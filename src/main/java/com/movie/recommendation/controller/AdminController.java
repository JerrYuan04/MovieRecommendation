package com.movie.recommendation.controller;

import com.movie.recommendation.entity.User;
import com.movie.recommendation.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserService userService;

    @GetMapping("/index")
    public String index(HttpSession session, Model model) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"admin".equals(user.getUsername())) {
            return "redirect:/";
        }
        return "admin/index";
    }

    @GetMapping("/user/list")
    public String userList(Model model) {
        model.addAttribute("users", userService.findAll());
        return "admin/user/list";
    }

    @GetMapping("/user/delete/{userId}")
    public String userDelete(@PathVariable Integer userId) {
        userService.delete(userId);
        return "redirect:/admin/user/list";
    }
    
    @GetMapping("/user/edit/{userId}")
    public String userEdit(@PathVariable Integer userId, Model model) {
        model.addAttribute("user", userService.findById(userId));
        return "admin/user/edit";
    }
    
    @PostMapping("/user/update")
    public String userUpdate(User user) {
        userService.update(user);
        return "redirect:/admin/user/list";
    }
}
