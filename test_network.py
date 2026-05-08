import requests

print("测试网络连接...")
try:
    response = requests.get("https://www.google.com", timeout=10)
    print(f"响应状态码: {response.status_code}")
    print("网络连接正常")
except Exception as e:
    print(f"网络连接失败: {e}")
    import traceback
    traceback.print_exc()