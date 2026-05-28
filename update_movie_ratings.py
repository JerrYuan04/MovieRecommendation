import requests
import mysql.connector
import logging
import time

# 配置日志
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
logger = logging.getLogger()

# ========== 配置 ==========
# 数据库配置
DB_HOST = "localhost"
DB_USER = "root"
DB_PASSWORD = "123456"
DB_DATABASE = "movie_recommendation"

# TMDB API 配置
TMDB_API_URL = "https://api.themoviedb.org/3"
TMDB_API_TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJhdWQiOiIyMWFlOTVjOTM1ZGMyNmIwOTEzODZlN2FiNGJmNTgyNiIsIm5iZiI6MTc3NzA1Nzk3OS4zMiwic3ViIjoiNjllYmMwYmI0OThjZjE0MDY2MDI4OGFmIiwic2NvcGVzIjpbImFwaV9yZWFkIl0sInZlcnNpb24iOjF9.kuVa_OhfRVzW854yEq4aM_kadllWLFSWSozybLLhneI"

# 连接数据库
def get_db_connection():
    """
    获取数据库连接
    """
    try:
        conn = mysql.connector.connect(
            host=DB_HOST,
            user=DB_USER,
            password=DB_PASSWORD,
            database=DB_DATABASE,
              charset="utf8mb4"
        )
        logger.info("数据库连接成功")
        return conn
    except Exception as e:
        logger.error(f"数据库连接失败: {e}")
        return None

# 获取数据库中的所有电影
def get_all_movies():
    """
    获取数据库中的所有电影
    """
    conn = get_db_connection()
    if not conn:
        return []
    
    try:
        cursor = conn.cursor(dictionary=True)
        cursor.execute("SELECT movie_id, title FROM movie")
        movies = cursor.fetchall()
        logger.info(f"成功获取 {len(movies)} 部电影")
        return movies
    except Exception as e:
        logger.error(f"获取电影失败: {e}")
        return []
    finally:
        if conn:
            conn.close()

# 从 TMDB API 获取电影评分
def get_movie_rating(title):
    """
    从 TMDB API 获取电影评分
    """
    headers = {
        "Authorization": f"Bearer {TMDB_API_TOKEN}"
    }
    
    # 搜索电影
    search_url = f"{TMDB_API_URL}/search/movie?query={title}"
    try:
        logger.info(f"搜索电影: {title}")
        response = requests.get(search_url, headers=headers, timeout=30)
        if response.status_code == 200:
            data = response.json()
            results = data.get('results', [])
            if results:
                # 取第一个结果的评分
                movie = results[0]
                rating = movie.get('vote_average', 0)
                logger.info(f"电影 {title} 的评分为: {rating}")
                return rating
            else:
                logger.warning(f"未找到电影: {title}")
                return 0
        else:
            logger.error(f"搜索电影失败: {response.status_code}")
            return 0
    except Exception as e:
        logger.error(f"获取电影评分时出错: {e}")
        return 0

# 更新电影评分到数据库
def update_movie_rating(movie_id, rating):
    """
    更新电影评分到数据库
    """
    conn = get_db_connection()
    if not conn:
        return False
    
    try:
        cursor = conn.cursor()
        cursor.execute("UPDATE movie SET rating = %s WHERE movie_id = %s", (rating, movie_id))
        conn.commit()
        logger.info(f"成功更新电影 ID {movie_id} 的评分为: {rating}")
        return True
    except Exception as e:
        logger.error(f"更新电影评分失败: {e}")
        return False
    finally:
        if conn:
            conn.close()

# 主函数
def main():
    """
    主函数
    """
    # 获取所有电影
    movies = get_all_movies()
    
    # 遍历电影，更新评分
    for movie in movies:
        movie_id = movie['movie_id']
        title = movie['title']
        
        # 获取评分
        rating = get_movie_rating(title)
        
        # 更新评分
        if rating > 0:
            update_movie_rating(movie_id, rating)
        
        # 避免请求过于频繁
        time.sleep(1)

if __name__ == "__main__":
    main()
