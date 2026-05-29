package com.movie.recommendation.mapper;

import com.movie.recommendation.entity.Movie;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MovieMapper {
    List<Movie> findAll();
    Movie findById(@Param("movieId") int movieId);
    Movie findByTmdbId(@Param("tmdbId") int tmdbId);
    Movie findByTitle(@Param("title") String title);
    List<Movie> findByType(@Param("type") String type);
    List<Movie> search(@Param("keyword") String keyword);
    void insert(Movie movie);
    void update(Movie movie);
    void delete(@Param("movieId") int movieId);
    List<Movie> findByIds(@Param("ids") List<Integer> ids);
    List<String> findAllTypes();
    List<String> findAllCountries();
    List<Movie> findTopRated(@Param("limit") int limit);
}
