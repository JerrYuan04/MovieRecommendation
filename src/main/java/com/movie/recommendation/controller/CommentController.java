package com.movie.recommendation.controller;

import com.movie.recommendation.entity.Comment;
import com.movie.recommendation.entity.User;
import com.movie.recommendation.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.util.List;

@Controller
@RequestMapping("/comment")
public class CommentController {

    @Autowired
    private CommentService commentService;

    // 添加评论
    @PostMapping("/add")
    public String addComment(@RequestParam Integer movieId, 
                           @RequestParam String content, 
                           HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        Comment comment = new Comment();
        comment.setUserId(user.getUserId());
        comment.setMovieId(movieId);
        comment.setContent(content);
        comment.setParentId(null); // 顶级评论

        commentService.addComment(comment);
        return "redirect:/movie/detail/" + movieId;
    }

    // 回复评论
    @PostMapping("/reply")
    public String replyComment(@RequestParam Integer movieId, 
                             @RequestParam Integer parentId, 
                             @RequestParam String content, 
                             HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "redirect:/user/login";
        }

        Comment comment = new Comment();
        comment.setUserId(user.getUserId());
        comment.setMovieId(movieId);
        comment.setContent(content);
        comment.setParentId(parentId);

        commentService.addComment(comment);
        return "redirect:/movie/detail/" + movieId;
    }

    // 点赞评论
    @PostMapping(value = "/like", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public String likeComment(@RequestParam Integer commentId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return "{\"success\": false, \"message\": \"请先登录\"}";
        }

        try {
            commentService.likeComment(commentId);
            return "{\"success\": true, \"message\": \"点赞成功\"}";
        } catch (Exception e) {
            return "{\"success\": false, \"message\": \"点赞失败\"}";
        }
    }

    // 获取评论列表（用于AJAX请求）
    @GetMapping(value = "/list/{movieId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Comment> getComments(@PathVariable Integer movieId) {
        return commentService.getCommentsByMovieId(movieId);
    }

    // 获取评论回复（用于AJAX请求）
    @GetMapping(value = "/replies/{parentId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Comment> getReplies(@PathVariable Integer parentId) {
        return commentService.getRepliesByParentId(parentId);
    }
}
