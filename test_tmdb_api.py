import requests

# TMDB API 令牌
TMDB_API_TOKEN = "eyJhbGciOiJIUzI1NiJ9.eyJhdWQiOiIyMWFlOTVjOTM1ZGMyNmIwOTEzODZlN2FiNGJmNTgyNiIsIm5iZiI6MTc3NzA1Nzk3OS4zMiwic3ViIjoiNjllYmMwYmI0OThjZjE0MDY2MDI4OGFmIiwic2NvcGVzIjpbImFwaV9yZWFkIl0sInZlcnNpb24iOjF9.kuVa_OhfRVzW854yEq4aM_kadllWLFSWSozybLLhneI"

# 请求头
headers = {
    "Authorization": f"Bearer {TMDB_API_TOKEN}"
}

# API URL
url = "https://api.themoviedb.org/3/movie/popular?page=1"

print("发送请求...")
try:
    response = requests.get(url, headers=headers, timeout=30)
    print(f"响应状态码: {response.status_code}")
    if response.status_code == 200:
        data = response.json()
        print(f"响应数据: {data}")
    else:
        print(f"响应内容: {response.text}")
except Exception as e:
    print(f"出错: {e}")
    import traceback
    traceback.print_exc()