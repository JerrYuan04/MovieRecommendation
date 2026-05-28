import requests
import json
import mysql.connector
from datetime import datetime
import sys

# 打印 Python 版本
print(f"Python 版本: {sys.version}")
# 打印当前工作目录
import os
print(f"当前工作目录: {os.getcwd()}")

# TMDB API 配置
TMDB_API_KEY = '21ae95c935dc26b091386e7ab4bf5826'
TMDB_BASE_URL = 'https://api.themoviedb.org/3'
TMDB_IMAGE_BASE_URL = 'https://image.tmdb.org/t/p/w500'

# 数据库配置
DB_CONFIG = {
    'host': 'localhost',
    'user': 'root',
    'password': '123456',
    'database': 'movie_recommendation',
      'charset': 'utf8mb4'
}

# 电影类型映射
GENRE_MAP = {
    28: '动作',
    12: '冒险',
    16: '动画',
    35: '喜剧',
    80: '犯罪',
    18: '剧情',
    10751: '家庭',
    14: '奇幻',
    36: '历史',
    27: '恐怖',
    10402: '音乐',
    9648: '悬疑',
    10749: '爱情',
    878: '科幻',
    53: '惊悚',
    10752: '战争',
    37: '西部'
}

def get_top_rated_movies(page=1, limit=20):
    """获取 Top Rated 电影列表"""
    url = f"{TMDB_BASE_URL}/movie/top_rated?api_key={TMDB_API_KEY}&language=zh-CN&page={page}"
    print(f"请求 Top Rated 电影 URL: {url}")
    try:
        response = requests.get(url, timeout=30)
        print(f"响应状态码: {response.status_code}")
        if response.status_code == 200:
            data = response.json()
            print(f"响应数据: {json.dumps(data, indent=2, ensure_ascii=False)[:1000]}...")
            return data.get('results', [])[:limit]
        else:
            print(f"响应失败: {response.status_code}")
            return []
    except Exception as e:
        print(f"请求 Top Rated 电影时出错: {e}")
        import traceback
        traceback.print_exc()
        return []

def get_popular_movies(page=1, limit=20):
    """获取 Popular 电影列表"""
    url = f"{TMDB_BASE_URL}/movie/popular?api_key={TMDB_API_KEY}&language=zh-CN&page={page}"
    print(f"请求 Popular 电影 URL: {url}")
    try:
        response = requests.get(url, timeout=30)
        print(f"响应状态码: {response.status_code}")
        if response.status_code == 200:
            data = response.json()
            print(f"响应数据: {json.dumps(data, indent=2, ensure_ascii=False)[:1000]}...")
            return data.get('results', [])[:limit]
        else:
            print(f"响应失败: {response.status_code}")
            return []
    except Exception as e:
        print(f"请求 Popular 电影时出错: {e}")
        import traceback
        traceback.print_exc()
        return []

def insert_movie_to_db(movie):
    """将电影数据插入数据库"""
    conn = mysql.connector.connect(**DB_CONFIG)
    cursor = conn.cursor()
    
    # 检查电影是否已存在
    cursor.execute("SELECT id FROM movie WHERE title = %s", (movie['title'],))
    if cursor.fetchone():
        print(f"电影 {movie['title']} 已存在，跳过")
        cursor.close()
        conn.close()
        return False
    
    # 准备插入数据
    title = movie.get('title', '')
    genre_ids = movie.get('genre_ids', [])
    # 取第一个类型作为电影类型
    genre = GENRE_MAP.get(genre_ids[0], '其他') if genre_ids else '其他'
    rating = movie.get('vote_average', 0.0)
    release_date = movie.get('release_date', '')
    # 转换日期格式
    if release_date:
        release_time = datetime.strptime(release_date, '%Y-%m-%d')
    else:
        release_time = datetime.now()
    poster_path = movie.get('poster_path', '')
    poster_url = f"{TMDB_IMAGE_BASE_URL}{poster_path}" if poster_path else ''
    overview = movie.get('overview', '')
    
    # 插入数据
    sql = """
    INSERT INTO movie (title, type, rating, release_time, poster_url, intro)
    VALUES (%s, %s, %s, %s, %s, %s)
    """
    try:
        cursor.execute(sql, (title, genre, rating, release_time, poster_url, overview))
        conn.commit()
        print(f"成功插入电影: {title}")
        cursor.close()
        conn.close()
        return True
    except Exception as e:
        print(f"插入电影 {title} 时出错: {e}")
        conn.rollback()
        cursor.close()
        conn.close()
        return False

def main():
    """主函数"""
    print("开始爬取 TMDB 电影数据...")
    
    try:
        # 爬取 Top Rated 电影
        print("爬取 Top Rated 电影...")
        top_rated_movies = get_top_rated_movies(page=1, limit=50)
        print(f"获取到 {len(top_rated_movies)} 部 Top Rated 电影")
        for movie in top_rated_movies:
            insert_movie_to_db(movie)
        
        # 爬取 Popular 电影
        print("爬取 Popular 电影...")
        popular_movies = get_popular_movies(page=1, limit=50)
        print(f"获取到 {len(popular_movies)} 部 Popular 电影")
        for movie in popular_movies:
            insert_movie_to_db(movie)
        
        print("爬取完成！")
    except Exception as e:
        print(f"爬取过程中出错: {e}")
        import traceback
        traceback.print_exc()

if __name__ == '__main__':
    main()
