package com.movie.recommendation.controller;

import com.movie.recommendation.service.MovieCrawlerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("/crawler")
public class CrawlerController {

    private static final Logger logger = LoggerFactory.getLogger(CrawlerController.class);

    @Autowired
    private MovieCrawlerService movieCrawlerService;

    @GetMapping("/run")
    public String runCrawler(Model model) {
        // 在后台线程中执行爬取任务
        Thread crawlerThread = new Thread(() -> {
            logger.info("开始后台爬取任务");
            int updatedCount = movieCrawlerService.crawlAndUpdateAllMovies();
            logger.info("后台爬取任务完成，成功更新 {} 部电影", updatedCount);
        });
        crawlerThread.setDaemon(true);
        crawlerThread.start();
        
        model.addAttribute("message", "爬取任务已启动！请通过状态页面查看进度");
        model.addAttribute("status", "正在爬取中...");
        
        return "crawler/result";
    }

    @GetMapping(value = "/status", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public String getStatus() {
        return movieCrawlerService.getStatus();
    }
}
