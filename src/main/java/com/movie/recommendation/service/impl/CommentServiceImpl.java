package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Comment;
import com.movie.recommendation.mapper.CommentMapper;
import com.movie.recommendation.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class CommentServiceImpl implements CommentService {

    @Autowired
    private CommentMapper commentMapper;

    @Override
    public void addComment(Comment comment) {
        comment.setCreateTime(new Date());
        comment.setLikes(0);
        commentMapper.insert(comment);
    }

    @Override
    public void updateComment(Comment comment) {
        commentMapper.update(comment);
    }

    @Override
    public void deleteComment(Integer commentId) {
        commentMapper.delete(commentId);
    }

    @Override
    public Comment getCommentById(Integer commentId) {
        return commentMapper.findById(commentId);
    }

    @Override
    public List<Comment> getCommentsByMovieId(Integer movieId) {
        return commentMapper.findByMovieId(movieId);
    }

    @Override
    public List<Comment> getCommentsByUserId(Integer userId) {
        return commentMapper.findByUserId(userId);
    }

    @Override
    public void likeComment(Integer commentId) {
        commentMapper.incrementLikes(commentId);
    }

    @Override
    public List<Comment> getRepliesByParentId(Integer parentId) {
        return commentMapper.findRepliesByParentId(parentId);
    }
}
