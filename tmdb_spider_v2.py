import requests
import pandas as pd
import time
import mysql.connector
import os
import sys
import logging
from datetime import datetime

# 配置日志
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(levelname)s - %(message)s',
    handlers=[
        logging.FileHandler("spider.log", encoding='utf-8'),
        logging.StreamHandler()
    ]
)

logger = logging.getLogger()

# 打印调试信息
logger.info(f"Python 版本: {sys.version}")
logger.info(f"当前目录: {os.getcwd()}")
logger.info("开始运行爬虫...")

# ========== 配置 ==========
TMDB_API_TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJhdWQiOiJhMDU3NmZkZDIzYWI1MTUyNzAzZTUxOGQxNDg0OTUyZSIsIm5iZiI6MTc3NzA1Nzk3OS4zMiwic3ViIjoiNjllYmMwYmI0OThjZjE0MDY2MDI4OGFmIiwic2NvcGVzIjpbImFwaV9yZWFkIl0sInZlcnNpb24iOjF9.D9BEcPf9c2OdHH3DPvd_7N9izzRV91a0IQ2ckCOv17M"
TMDB_API_URL = "https://api.themoviedb.org/3"
OUTPUT_CSV = "tmdb_movies.csv"

# 数据库配置
DB_CONFIG = {
    'host': 'localhost',
    'user': 'root',
    'password': '123456',
    'database': 'movie_recommendation',
      'charset': 'utf8mb4'
}

# ========== 定义函数 ==========
def get_tmdb_movies():
    """
    从 TMDB API 获取电影数据
    """
    headers = {
        "Authorization": f"Bearer {TMDB_API_TOKEN}"
    }
    movies = []
    
    # 获取热门电影
    for page in range(1, 25):  # 获取前 4 页数据
        url = f"{TMDB_API_URL}/movie/popular?page={page}"
        logger.info(f"获取热门电影，页码: {page}")
        try:
            response = requests.get(url, headers=headers, timeout=30)
            if response.status_code == 200:
                data = response.json()
                results = data.get('results', [])
                for movie in results:
                    movies.append({
                        "id": movie.get('id'),
                        "title": movie.get('title'),
                        "original_title": movie.get('original_title'),
                        "release_date": movie.get('release_date'),
                        "genre_ids": movie.get('genre_ids', []),
                        "rating": movie.get('vote_average'),
                        "poster_url": f"https://image.tmdb.org/t/p/w500{movie.get('poster_path')}" if movie.get('poster_path') else "",
                        "intro": movie.get('overview'),
                        "country": ",".join(movie.get('origin_country') or [])
                    })
                logger.info(f"成功获取第 {page} 页热门电影，共 {len(results)} 部")
            else:
                logger.error(f"获取热门电影失败: {response.status_code}")
        except Exception as e:
            logger.error(f"获取热门电影时出错: {e}")
        time.sleep(1)  # 避免请求过于频繁
    
    return movies

def get_genre_name(genre_id):
    """
    根据类型 ID 获取类型名称
    """
    # 数据库中已有的类别
    db_genres = ["动作", "冒险", "动画", "喜剧", "犯罪", "剧情", "家庭", "奇幻", "历史", "恐怖", "音乐", "悬疑", "爱情", "科幻", "惊悚", "战争", "西部"]
    
    genre_map = {
        28: "动作",
        12: "冒险",
        16: "动画",
        35: "喜剧",
        80: "犯罪",
        18: "剧情",
        10751: "家庭",
        14: "奇幻",
        36: "历史",
        27: "恐怖",
        10402: "音乐",
        9648: "悬疑",
        10749: "爱情",
        878: "科幻",
        53: "惊悚",
        10752: "战争",
        37: "西部"
    }
    
    genre_name = genre_map.get(genre_id, "其他")
    # 只有数据库中已有的类别才会被使用
    if genre_name not in db_genres:
        genre_name = "其他"
    
    return genre_name

def parse_movie(movie):
    """
    提取电影关键信息
    """
    genre_ids = movie.get('genre_ids', [])
    # 取第一个类型作为电影类型
    genre = get_genre_name(genre_ids[0]) if genre_ids else "其他"
    
    return {
        "id": movie.get('id'),
        "title": movie.get('title'),
        "original_title": movie.get('original_title'),
        "release_date": movie.get('release_date'),
        "type": genre,
        "rating": movie.get('rating'),
        "poster_url": movie.get('poster_url'),
        "intro": movie.get('intro'),
        "country": movie.get('country')
    }

def insert_movie_to_db(movie):
    """
    将电影数据插入数据库
    """
    conn = mysql.connector.connect(**DB_CONFIG)
    cursor = conn.cursor()
    
    # 检查电影是否已存在
    try:
        cursor.execute("SELECT title FROM movie WHERE tmdb_id = %s OR title = %s", (movie.get('id'), movie['title']))
        if cursor.fetchone():
            logger.info(f"电影已存在，跳过: {movie['title']}")
            cursor.close()
            conn.close()
            return False
    except Exception as e:
        logger.error(f"检查电影是否已存在时出错: {e}")
        cursor.close()
        conn.close()
        return False
    
    # 准备插入数据
    title = movie.get('title', '')
    genre = movie.get('type', '其他')
    release_date = movie.get('release_date', '')
    # 转换日期格式
    if release_date:
        try:
            release_time = datetime.strptime(release_date, '%Y-%m-%d')
        except:
            release_time = datetime.now()
    else:
        release_time = datetime.now()
    poster_url = movie.get('poster_url', '')
    overview = movie.get('intro', '')
    
    # 插入数据
    sql = """
    INSERT INTO movie (tmdb_id, title, type, release_time, poster_url, intro, rating, country)
    VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
    """
    try:
        # 确保 release_time 是 date 类型
        release_date = release_time.date() if hasattr(release_time, 'date') else release_time
        cursor.execute(sql, (movie.get('id'), title, genre, release_date, poster_url, overview, movie.get('rating'), movie.get('country')))
        conn.commit()
        logger.info(f"成功插入电影: {title}")
        cursor.close()
        conn.close()
        return True
    except Exception as e:
        logger.error(f"插入电影时出错: {e}")
        conn.rollback()
        cursor.close()
        conn.close()
        return False

# ========== 主抓取流程 ==========
all_movies = []

logger.info("开始抓取电影数据...")

# 从 TMDB API 获取电影数据
logger.info("步骤 1: 从 TMDB API 获取电影数据")
tmdb_movies = get_tmdb_movies()
logger.info(f"步骤 1 完成，成功获取 {len(tmdb_movies)} 部电影")

logger.info("\n步骤 2: 开始处理电影数据...")
# 处理电影数据
count = 0
for movie in tmdb_movies:
    parsed_movie = parse_movie(movie)
    all_movies.append(parsed_movie)
    success = insert_movie_to_db(parsed_movie)
    if success:
        logger.info(f"成功插入电影: {parsed_movie['title']}")
    else:
        logger.info(f"插入电影失败: {parsed_movie['title']}")
    count += 1
    # 每处理 10 部电影，打印一次进度
    if count % 10 == 0:
        logger.info(f"已处理 {count} 部电影")

# 保存到 CSV
logger.info("\n步骤 3: 保存数据到 CSV")
df = pd.DataFrame(all_movies)
df.to_csv(OUTPUT_CSV, index=False, encoding="utf-8-sig")
logger.info(f"完成！总共抓取 {len(all_movies)} 条电影数据，已保存到 {OUTPUT_CSV}")
