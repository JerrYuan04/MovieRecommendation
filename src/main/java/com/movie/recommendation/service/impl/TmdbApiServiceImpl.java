package com.movie.recommendation.service.impl;

import com.movie.recommendation.entity.Movie;
import com.movie.recommendation.service.TmdbApiService;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.text.ParseException;
import java.text.SimpleDateFormat;

@Service
public class TmdbApiServiceImpl implements TmdbApiService {

    private static final Logger logger = LoggerFactory.getLogger(TmdbApiServiceImpl.class);

    @Value("${tmdb.api.key:a0576fdd23ab5152703e518d1484952e}")
    private String apiKey;

    @Value("${tmdb.api.token:}")
    private String apiToken;

    @Value("${tmdb.api.base.url:https://api.themoviedb.org/3}")
    private String baseUrl;

    @Value("${tmdb.image.base.url:https://image.tmdb.org/t/p/w500}")
    private String imageBaseUrl;

    @Override
    public Movie getMovieDetail(int tmdbId) {
        try {
            String urlStr = buildUrl(String.format("/movie/%d", tmdbId), "language=zh-CN&append_to_response=credits");
            logger.info("正在获取电影详情: TMDB ID={}, URL={}", tmdbId, urlStr);
            
            String response = fetchUrl(urlStr);
            if (response == null) {
                logger.warn("获取电影详情失败: TMDB ID={}, 响应为空", tmdbId);
                return null;
            }
            logger.debug("获取到电影数据: TMDB ID={}, 响应长度={}", tmdbId, response.length());
            return parseMovieJson(new JSONObject(response));
        } catch (Exception e) {
            logger.error("获取电影详情异常: TMDB ID={}, 错误={}", tmdbId, e.getMessage());
            return null;
        }
    }

    @Override
    public Movie getMovieDetailByTitle(String title) {
        if (title == null || title.isEmpty()) {
            logger.warn("电影标题为空");
            return null;
        }
        try {
            String encodedTitle;
            try {
                encodedTitle = URLEncoder.encode(title, StandardCharsets.UTF_8.name());
            } catch (UnsupportedEncodingException e) {
                encodedTitle = title;
            }
            String urlStr = buildUrl("/search/movie", "language=zh-CN&query=" + encodedTitle);
            logger.info("正在搜索电影: 标题={}, URL={}", title, urlStr);
            
            String response = fetchUrl(urlStr);
            if (response == null) {
                logger.warn("搜索电影失败: 标题={}, 响应为空", title);
                return null;
            }
            
            JSONObject jsonResponse = new JSONObject(response);
            JSONArray results = jsonResponse.getJSONArray("results");
            if (results.length() > 0) {
                int tmdbId = results.getJSONObject(0).getInt("id");
                String foundTitle = results.getJSONObject(0).getString("title");
                logger.info("搜索成功: 找到电影 '{}' (TMDB ID={})", foundTitle, tmdbId);
                return getMovieDetail(tmdbId);
            } else {
                logger.warn("未找到电影: 标题={}", title);
            }
        } catch (Exception e) {
            logger.error("搜索电影异常: 标题={}, 错误={}", title, e.getMessage());
        }
        return null;
    }

    @Override
    public List<Movie> getPopularMovies(int page) {
        List<Movie> movies = new ArrayList<>();
        try {
            String urlStr = buildUrl("/movie/popular", "language=zh-CN&page=" + page);
            logger.info("Fetching TMDB popular movies: page={}, URL={}", page, urlStr);

            String response = fetchUrl(urlStr);
            if (response == null) {
                logger.warn("Failed to fetch TMDB popular movies: page={}", page);
                return movies;
            }

            JSONArray results = new JSONObject(response).optJSONArray("results");
            if (results == null) {
                return movies;
            }

            for (int i = 0; i < results.length(); i++) {
                JSONObject item = results.getJSONObject(i);
                int tmdbId = item.optInt("id", 0);
                Movie movie = tmdbId > 0 ? getMovieDetail(tmdbId) : parseMovieJson(item);
                if (movie != null && movie.getTitle() != null && !movie.getTitle().isEmpty()) {
                    movies.add(movie);
                }
            }
        } catch (Exception e) {
            logger.error("Failed to fetch TMDB popular movies: page={}, error={}", page, e.getMessage());
        }
        return movies;
    }

    private String buildUrl(String path, String query) {
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        StringBuilder url = new StringBuilder(normalizedBaseUrl).append(path);
        if (query != null && !query.isEmpty()) {
            url.append("?").append(query);
        }
        if (!hasBearerToken()) {
            url.append(url.indexOf("?") >= 0 ? "&" : "?").append("api_key=").append(apiKey);
        }
        return url.toString();
    }

    private boolean hasBearerToken() {
        return apiToken != null && !apiToken.trim().isEmpty();
    }

    private String fetchUrl(String urlStr) {
        if (urlStr == null || urlStr.isEmpty()) {
            logger.warn("URL为空");
            return null;
        }
        
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36");
            conn.setRequestProperty("Accept", "application/json");
            if (hasBearerToken()) {
                conn.setRequestProperty("Authorization", "Bearer " + apiToken.trim());
            }
            
            int responseCode = conn.getResponseCode();
            logger.debug("HTTP响应码: {}", responseCode);
            
            if (responseCode != HttpURLConnection.HTTP_OK) {
                // 读取错误信息
                InputStream errorStream = conn.getErrorStream();
                if (errorStream != null) {
                    BufferedReader errorReader = new BufferedReader(new InputStreamReader(errorStream, StandardCharsets.UTF_8));
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = errorReader.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    logger.error("HTTP请求失败: 响应码={}, 错误信息={}", responseCode, errorResponse.toString());
                    errorReader.close();
                } else {
                    logger.error("HTTP请求失败: 响应码={}", responseCode);
                }
                return null;
            }
            
            InputStream inputStream = conn.getInputStream();
            reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        } catch (MalformedURLException e) {
            logger.error("URL格式错误: {}", urlStr);
            return null;
        } catch (java.net.SocketTimeoutException e) {
            logger.error("连接超时: {}", urlStr);
            return null;
        } catch (java.net.ConnectException e) {
            logger.error("连接失败，可能是网络问题或API不可访问: {}", urlStr);
            return null;
        } catch (Exception e) {
            logger.error("获取URL内容异常: {}, 错误={}", urlStr, e.getMessage());
            return null;
        } finally {
            closeResources(reader, conn);
        }
    }

    private void closeResources(BufferedReader reader, HttpURLConnection conn) {
        if (reader != null) {
            try {
                reader.close();
            } catch (Exception e) {
                // ignore
            }
        }
        if (conn != null) {
            conn.disconnect();
        }
    }

    private Movie parseMovieJson(JSONObject json) {
        Movie movie = new Movie();
        
        try {
            if (json.has("id")) {
                movie.setTmdbId(json.getInt("id"));
            }
        } catch (Exception e) {
            logger.warn("解析TMDB ID失败: {}", e.getMessage());
        }
        
        try {
            if (json.has("title")) {
                movie.setTitle(json.getString("title"));
            }
        } catch (Exception e) {
            logger.warn("解析标题失败: {}", e.getMessage());
        }
        
        try {
            if (json.has("genres")) {
                JSONArray genres = json.getJSONArray("genres");
                if (genres.length() > 0) {
                    movie.setType(genres.getJSONObject(0).getString("name"));
                } else {
                    movie.setType("其他");
                }
            } else {
                movie.setType("其他");
            }
        } catch (Exception e) {
            logger.warn("解析类型失败: {}", e.getMessage());
            movie.setType("其他");
        }
        
        try {
            if (json.has("release_date")) {
                String releaseDate = json.getString("release_date");
                if (!releaseDate.isEmpty()) {
                    try {
                        movie.setReleaseTime(new SimpleDateFormat("yyyy-MM-dd").parse(releaseDate));
                    } catch (ParseException e) {
                        movie.setReleaseTime(new Date());
                    }
                } else {
                    movie.setReleaseTime(new Date());
                }
            } else {
                movie.setReleaseTime(new Date());
            }
        } catch (Exception e) {
            logger.warn("解析上映时间失败: {}", e.getMessage());
            movie.setReleaseTime(new Date());
        }
        
        try {
            if (json.has("overview")) {
                movie.setIntro(json.getString("overview"));
            }
        } catch (Exception e) {
            logger.warn("解析简介失败: {}", e.getMessage());
        }
        
        try {
            if (json.has("poster_path")) {
                String posterPath = json.getString("poster_path");
                if (!posterPath.isEmpty()) {
                    movie.setPosterUrl(imageBaseUrl + posterPath);
                }
            }
        } catch (Exception e) {
            logger.warn("解析海报路径失败: {}", e.getMessage());
        }
        
        try {
            if (json.has("vote_average")) {
                movie.setRating(json.getDouble("vote_average"));
            }
        } catch (Exception e) {
            logger.warn("解析评分失败: {}", e.getMessage());
        }

        try {
            JSONArray countries = json.optJSONArray("production_countries");
            if (countries != null && countries.length() > 0) {
                List<String> names = new ArrayList<>();
                for (int i = 0; i < countries.length(); i++) {
                    String name = countries.getJSONObject(i).optString("name", "").trim();
                    if (!name.isEmpty()) {
                        names.add(name);
                    }
                }
                if (!names.isEmpty()) {
                    movie.setCountry(String.join(",", names));
                }
            } else {
                JSONArray originCountries = json.optJSONArray("origin_country");
                if (originCountries != null && originCountries.length() > 0) {
                    List<String> names = new ArrayList<>();
                    for (int i = 0; i < originCountries.length(); i++) {
                        String name = originCountries.optString(i, "").trim();
                        if (!name.isEmpty()) {
                            names.add(name);
                        }
                    }
                    if (!names.isEmpty()) {
                        movie.setCountry(String.join(",", names));
                    }
                }
            }
        } catch (Exception e) {
            logger.warn("解析国家/地区失败: {}", e.getMessage());
        }
        
        try {
            if (json.has("tagline")) {
                movie.setTags(json.getString("tagline"));
            }
        } catch (Exception e) {
            logger.warn("解析标签失败: {}", e.getMessage());
        }
        
        try {
            if (json.has("credits")) {
                JSONObject credits = json.getJSONObject("credits");
                
                try {
                    if (credits.has("cast")) {
                        JSONArray cast = credits.getJSONArray("cast");
                        StringBuilder actors = new StringBuilder();
                        for (int i = 0; i < Math.min(5, cast.length()); i++) {
                            if (i > 0) {
                                actors.append(", ");
                            }
                            actors.append(cast.getJSONObject(i).getString("name"));
                        }
                        movie.setActors(actors.toString());
                    }
                } catch (Exception e) {
                    logger.warn("解析演员列表失败: {}", e.getMessage());
                }
                
                try {
                    if (credits.has("crew")) {
                        JSONArray crew = credits.getJSONArray("crew");
                        StringBuilder directors = new StringBuilder();
                        for (int i = 0; i < crew.length(); i++) {
                            JSONObject member = crew.getJSONObject(i);
                            if ("Director".equals(member.getString("job"))) {
                                if (directors.length() > 0) {
                                    directors.append(", ");
                                }
                                directors.append(member.getString("name"));
                            }
                        }
                        movie.setDirectors(directors.toString());
                    }
                } catch (Exception e) {
                    logger.warn("解析导演列表失败: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            logger.warn("解析演职员信息失败: {}", e.getMessage());
        }
        
        logger.debug("解析电影完成: TMDB ID={}, 标题={}, 演员={}, 导演={}", 
                     movie.getTmdbId(), movie.getTitle(), movie.getActors(), movie.getDirectors());
        return movie;
    }
}
