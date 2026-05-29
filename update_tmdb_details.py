import logging
import time
from datetime import datetime
from urllib.parse import quote

import mysql.connector
import requests

TMDB_API_TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJhdWQiOiJhMDU3NmZkZDIzYWI1MTUyNzAzZTUxOGQxNDg0OTUyZSIsIm5iZiI6MTc3NzA1Nzk3OS4zMiwic3ViIjoiNjllYmMwYmI0OThjZjE0MDY2MDI4OGFmIiwic2NvcGVzIjpbImFwaV9yZWFkIl0sInZlcnNpb24iOjF9.D9BEcPf9c2OdHH3DPvd_7N9izzRV91a0IQ2ckCOv17M"
TMDB_API_URL = "https://api.themoviedb.org/3"
IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w500"

DB_CONFIG = {
    "host": "localhost",
    "user": "root",
    "password": "123456",
    "database": "movie_recommendation",
    "charset": "utf8mb4",
}

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s - %(levelname)s - %(message)s",
    handlers=[
        logging.FileHandler("tmdb_details_update.log", encoding="utf-8"),
        logging.StreamHandler(),
    ],
)
logger = logging.getLogger(__name__)


def request_tmdb(path):
    headers = {
        "Authorization": f"Bearer {TMDB_API_TOKEN}",
        "Accept": "application/json",
    }
    for attempt in range(1, 4):
        try:
            response = requests.get(f"{TMDB_API_URL}{path}", headers=headers, timeout=30)
            if response.status_code != 200:
                logger.warning("TMDB request failed %s: %s", response.status_code, path)
                return None
            return response.json()
        except requests.RequestException as e:
            logger.warning("TMDB request error attempt %s/3: %s | %s", attempt, e, path)
            time.sleep(attempt * 2)
    return None


def search_tmdb_id(title):
    data = request_tmdb(f"/search/movie?language=zh-CN&query={quote(title)}")
    if not data:
        return None
    results = data.get("results") or []
    return results[0].get("id") if results else None


def fetch_movie_detail(tmdb_id):
    return request_tmdb(f"/movie/{tmdb_id}?language=zh-CN&append_to_response=credits")


def parse_release_date(value):
    if not value:
        return None
    try:
        return datetime.strptime(value, "%Y-%m-%d").date()
    except ValueError:
        return None


def parse_detail(detail):
    cast = (detail.get("credits") or {}).get("cast") or []
    crew = (detail.get("credits") or {}).get("crew") or []
    genres = detail.get("genres") or []

    actors = ", ".join(
        person.get("name", "").strip()
        for person in cast[:5]
        if person.get("name")
    )
    directors = ", ".join(
        person.get("name", "").strip()
        for person in crew
        if person.get("job") == "Director" and person.get("name")
    )
    tags = ", ".join(
        genre.get("name", "").strip()
        for genre in genres
        if genre.get("name")
    )
    countries = ", ".join(
        country.get("name", "").strip()
        for country in (detail.get("production_countries") or [])
        if country.get("name")
    )
    tagline = (detail.get("tagline") or "").strip()
    if tagline:
        tags = f"{tags}, {tagline}" if tags else tagline

    poster_path = detail.get("poster_path")
    return {
        "tmdb_id": detail.get("id"),
        "title": detail.get("title"),
        "type": genres[0].get("name") if genres else None,
        "release_time": parse_release_date(detail.get("release_date")),
        "intro": detail.get("overview"),
        "poster_url": f"{IMAGE_BASE_URL}{poster_path}" if poster_path else None,
        "rating": detail.get("vote_average"),
        "actors": actors or None,
        "directors": directors or None,
        "tags": tags or None,
        "country": countries or None,
    }


def get_movies_to_update(cursor):
    cursor.execute(
        """
        SELECT movie_id, tmdb_id, title
        FROM movie
        WHERE tmdb_id IS NOT NULL
        ORDER BY movie_id
        """
    )
    return cursor.fetchall()

def update_movie(cursor, movie_id, data):
    cursor.execute(
        """
        UPDATE movie
        SET title = COALESCE(%s, title),
            type = COALESCE(%s, type),
            release_time = COALESCE(%s, release_time),
            intro = COALESCE(%s, intro),
            poster_url = COALESCE(%s, poster_url),
            rating = COALESCE(%s, rating),
            actors = COALESCE(%s, actors),
            directors = COALESCE(%s, directors),
            tags = COALESCE(%s, tags),
            country = COALESCE(%s, country)
        WHERE movie_id = %s
        """,
        (
            data.get("title"),
            data.get("type"),
            data.get("release_time"),
            data.get("intro"),
            data.get("poster_url"),
            data.get("rating"),
            data.get("actors"),
            data.get("directors"),
            data.get("tags"),
            data.get("country"),
            movie_id,
        ),
    )
def main():
    conn = mysql.connector.connect(**DB_CONFIG)
    cursor = conn.cursor(dictionary=True)
    movies = get_movies_to_update(cursor)
    logger.info("Need to update %s movies", len(movies))

    updated = 0
    skipped = 0
    for index, movie in enumerate(movies, start=1):
        tmdb_id = movie.get("tmdb_id")
        if not tmdb_id:
            skipped += 1
            logger.warning("[%s/%s] TMDB not found: %s", index, len(movies), movie["title"])
            continue

        detail = fetch_movie_detail(tmdb_id)
        if not detail:
            skipped += 1
            continue

        data = parse_detail(detail)
        update_movie(cursor, movie["movie_id"], data)
        conn.commit()
        updated += 1
        logger.info(
            "[%s/%s] Updated %s | actors=%s | directors=%s",
            index,
            len(movies),
            movie["title"],
            data.get("actors"),
            data.get("directors"),
        )
        time.sleep(0.2)

    cursor.close()
    conn.close()
    logger.info("Done. updated=%s skipped=%s", updated, skipped)


if __name__ == "__main__":
    main()
