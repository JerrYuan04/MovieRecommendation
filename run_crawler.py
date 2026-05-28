import subprocess
import time
import requests

# 编译项目
print("正在编译项目...")
result = subprocess.run(["mvn", "clean", "compile", "-q"], cwd="d:/Download/java/MovieRecommendation", capture_output=True, text=True)
if result.returncode != 0:
    print("编译失败:", result.stderr)
    exit(1)
print("编译成功")

# 启动应用
print("正在启动应用...")
process = subprocess.Popen(["mvn", "spring-boot:run"], cwd="d:/Download/java/MovieRecommendation")

# 等待应用启动
print("等待应用启动...")
time.sleep(15)

# 检查应用是否启动成功
try:
    response = requests.get("http://localhost:8080/movie/list")
    if response.status_code == 200:
        print("应用启动成功")
        
        # 执行爬取
        print("正在执行爬取...")
        response = requests.get("http://localhost:8080/crawler/run")
        if response.status_code == 200:
            print("爬取完成:", response.text)
        else:
            print("爬取失败:", response.status_code)
    else:
        print("应用启动失败:", response.status_code)
except Exception as e:
    print("无法连接到应用:", str(e))

# 保持应用运行
print("应用正在运行...")
time.sleep(30)
