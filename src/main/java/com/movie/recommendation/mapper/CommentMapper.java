package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.Comment;
import java.util.List;

public interface CommentMapper {
    void insert(Comment comment);
    void update(Comment comment);
    void delete(Integer commentId);
    Comment findById(Integer commentId);
    List<Comment> findByMovieId(Integer movieId);
    List<Comment> findByUserId(Integer userId);
    void incrementLikes(Integer commentId);
    List<Comment> findRepliesByParentId(Integer parentId);
}
