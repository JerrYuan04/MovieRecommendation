package com.movie.recommendation.service;

import com.movie.recommendation.entity.Comment;
import java.util.List;

public interface CommentService {
    void addComment(Comment comment);
    void updateComment(Comment comment);
    void deleteComment(Integer commentId);
    Comment getCommentById(Integer commentId);
    List<Comment> getCommentsByMovieId(Integer movieId);
    List<Comment> getCommentsByUserId(Integer userId);
    void likeComment(Integer commentId);
    List<Comment> getRepliesByParentId(Integer parentId);
}
