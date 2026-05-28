-- 创建数据库
CREATE DATABASE IF NOT EXISTS movie_recommendation CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE movie_recommendation;

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(50),
    phone VARCHAR(20),
    email VARCHAR(100),
    avatar LONGTEXT,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 影片表
CREATE TABLE IF NOT EXISTS movie (
    movie_id INT PRIMARY KEY AUTO_INCREMENT,
    tmdb_id INT UNIQUE,
    title VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL,
    release_time DATE NOT NULL,
    intro TEXT,
    poster_url VARCHAR(255),
    rating DECIMAL(3,1),
    tags VARCHAR(255),
    actors VARCHAR(500),
    directors VARCHAR(255)
);

-- 评分表
CREATE TABLE IF NOT EXISTS rating (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    movie_id INT NOT NULL,
    score DECIMAL(2,1) NOT NULL,
    FOREIGN KEY (user_id) REFERENCES user(user_id) ON DELETE CASCADE,
    FOREIGN KEY (movie_id) REFERENCES movie(movie_id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_movie (user_id, movie_id)
);

-- 观影记录表
CREATE TABLE IF NOT EXISTS watch_history (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    movie_id INT NOT NULL,
    watch_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user(user_id) ON DELETE CASCADE,
    FOREIGN KEY (movie_id) REFERENCES movie(movie_id) ON DELETE CASCADE
);

-- 收藏表
CREATE TABLE IF NOT EXISTS collect (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    movie_id INT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user(user_id) ON DELETE CASCADE,
    FOREIGN KEY (movie_id) REFERENCES movie(movie_id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_movie (user_id, movie_id)
);

-- 不感兴趣影片表
CREATE TABLE IF NOT EXISTS not_interested (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    movie_id INT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user(user_id) ON DELETE CASCADE,
    FOREIGN KEY (movie_id) REFERENCES movie(movie_id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_movie (user_id, movie_id)
);

-- 插入测试数据
-- 插入用户数据
INSERT INTO user (username, password) VALUES
('admin', '123456'),
('user1', '123456'),
('user2', '123456');

-- 插入影片数据
INSERT INTO movie (title, type, release_time, intro, poster_url, rating) VALUES
('肖申克的救赎', '剧情', '1994-09-23', '讲述了银行家安迪被冤枉入狱后，通过自己的智慧和毅力最终逃脱的故事', 'https://image.tmdb.org/t/p/original/q6y0Go1tsGEsmtFryDOJo3dEmqu.jpg', 9.3),
('霸王别姬', '剧情', '1993-01-01', '讲述了两位京剧演员半个世纪的命运纠葛', 'https://image.tmdb.org/t/p/original/2bXbqYdUdNVa8VIWXVfclP2ICtT.jpg', 9.6),
('阿甘正传', '剧情', '1994-06-23', '讲述了智商低下但心地善良的阿甘的一生', 'https://image.tmdb.org/t/p/original/qvnt5VrPB4Yg35W1tOUCmQj5WPi.jpg', 9.0),
('泰坦尼克号', '爱情', '1997-11-01', '讲述了泰坦尼克号沉船事故中一段跨越阶级的爱情故事', 'https://image.tmdb.org/t/p/original/9xjZS2rlVxm8SFx8kPC3aIGCOYQ.jpg', 8.9),
('这个杀手不太冷', '动作', '1994-09-14', '讲述了职业杀手里昂与小女孩玛蒂尔达之间的故事', 'https://image.tmdb.org/t/p/original/3Zb246qE3iNn498jvUpsG360d9s.jpg', 9.4),
('千与千寻', '动画', '2001-07-20', '讲述了少女千寻意外来到神灵世界后发生的故事', 'https://image.tmdb.org/t/p/original/39wmItIWsg5sZMyRUHLkWBcuVCM.jpg', 9.3),
('盗梦空间', '科幻', '2010-07-16', '讲述了一群窃贼通过梦境窃取他人秘密的故事', 'https://image.tmdb.org/t/p/original/7gBx3H536r50GjXBYUx4yC5OqYB.jpg', 8.8),
('星际穿越', '科幻', '2014-11-07', '讲述了一组宇航员通过虫洞进行星际旅行的故事', 'https://image.tmdb.org/t/p/original/xu9zaAevzQ5nnrsXN6JcahLnG4i.jpg', 9.3),
('摔跤吧！爸爸', '剧情', '2016-12-23', '讲述了一位父亲培养女儿成为摔跤冠军的故事', 'https://image.tmdb.org/t/p/original/4Gf7I10N9D5Q65Q9z4R58fczz4J.jpg', 9.0),
('疯狂动物城', '动画', '2016-03-04', '讲述了兔子朱迪成为警察后破案的故事', 'https://image.tmdb.org/t/p/original/jlGmlFOcfo8n5tURmhC7YVd4Iyy.jpg', 8.8);

-- 插入评分数据
INSERT INTO rating (user_id, movie_id, score) VALUES
(1, 1, 5.0),
(1, 2, 4.5),
(1, 3, 4.0),
(2, 1, 4.5),
(2, 4, 5.0),
(2, 6, 4.0),
(3, 3, 5.0),
(3, 5, 4.5),
(3, 7, 4.0);

-- 插入观影记录
INSERT INTO watch_history (user_id, movie_id) VALUES
(1, 1),
(1, 2),
(1, 3),
(2, 1),
(2, 4),
(2, 6),
(3, 3),
(3, 5),
(3, 7);

-- 插入收藏数据
INSERT INTO collect (user_id, movie_id) VALUES
(1, 1),
(1, 2),
(2, 4),
(2, 6),
(3, 3),
(3, 5);
