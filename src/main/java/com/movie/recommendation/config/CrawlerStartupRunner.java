package com.movie.recommendation.config;

import com.movie.recommendation.service.MovieCrawlerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CrawlerStartupRunner implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(CrawlerStartupRunner.class);

    @Autowired
    private MovieCrawlerService movieCrawlerService;

    @Value("${crawler.auto-start:false}")
    private boolean autoStart;

    @Override
    public void run(String... args) {
        if (!autoStart) {
            logger.info("Crawler auto-start is disabled");
            return;
        }

        Thread crawlerThread = new Thread(() -> {
            logger.info("Starting automatic movie crawler");
            try {
                int updatedCount = movieCrawlerService.crawlAndUpdateAllMovies();
                logger.info("Automatic movie crawler finished. Updated {} movies", updatedCount);
            } catch (Exception e) {
                logger.error("Automatic movie crawler failed: {}", e.getMessage());
            }
        });
        crawlerThread.setDaemon(true);
        crawlerThread.start();

        logger.info("Crawler service started in background");
    }
}
