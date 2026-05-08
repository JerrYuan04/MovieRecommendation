# 个性化影片推荐系统

## 项目简介

这是一个基于Spring Boot和MySQL的个性化影片推荐系统，采用协同过滤算法和基于内容的推荐算法相结合的混合推荐策略，为用户提供个性化的影片推荐。

## 技术栈

- 开发工具：IntelliJ IDEA
- 后端框架：Spring Boot 2.7.15
- 数据库：MySQL 8.0
- 前端：HTML + CSS + JavaScript
- 模板引擎：Thymeleaf
- 构建工具：Maven
- JDK：1.8

## 项目结构

```
MovieRecommendation/
├── src/
│   ├── main/
│   │   ├── java/com/movie/recommendation/
│   │   │   ├── controller/       # 控制器
│   │   │   ├── entity/           # 实体类
│   │   │   ├── mapper/           # Mapper接口
│   │   │   ├── service/          # 服务层
│   │   │   └── MovieRecommendationApplication.java  # 应用主类
│   │   ├── resources/
│   │   │   ├── mapper/           # XML映射文件
│   │   │   ├── sql/              # SQL脚本
│   │   │   ├── templates/        # 前端页面
│   │   │   └── application.yml   # 配置文件
│   └── test/                     # 测试代码
├── pom.xml                       # Maven配置文件
└── README.md                     # 项目说明
```

## 数据库配置

1. 确保MySQL 8.0已安装并运行
2. 使用Navicat或其他数据库管理工具连接MySQL
3. 执行`src/main/resources/sql/create_database.sql`脚本创建数据库和表结构

## 项目配置

修改`src/main/resources/application.yml`文件中的数据库连接信息：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/movie_recommendation?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=UTC
    username: root  # 替换为你的MySQL用户名
    password: 123456  # 替换为你的MySQL密码
    driver-class-name: com.mysql.cj.jdbc.Driver
```

## 启动步骤

1. 使用IntelliJ IDEA打开项目
2. 等待Maven依赖下载完成
3. 运行`MovieRecommendationApplication.java`主类
4. 访问`http://localhost:8080`进入系统

## 测试数据

系统已内置以下测试数据：

### 用户数据
- 管理员账号：admin / 123456
- 普通用户1：user1 / 123456
- 普通用户2：user2 / 123456

### 影片数据
- 肖申克的救赎（剧情）
- 霸王别姬（剧情）
- 阿甘正传（剧情）
- 泰坦尼克号（爱情）
- 这个杀手不太冷（动作）
- 千与千寻（动画）
- 盗梦空间（科幻）
- 星际穿越（科幻）
- 摔跤吧！爸爸（剧情）
- 疯狂动物城（动画）

## 功能说明

### 用户模块
- 注册：新用户注册
- 登录：用户登录
- 退出：用户退出

### 影片模块
- 列表展示：展示所有影片
- 详情查看：查看影片详细信息
- 分类：按类型筛选影片
- 搜索：按关键词搜索影片

### 用户行为
- 记录浏览：自动记录用户观影历史
- 评分：用户对影片进行评分
- 收藏：用户收藏影片
- 观影历史：查看用户的观影记录

### 推荐模块
- 基于协同过滤算法：根据用户的评分行为推荐
- 基于内容推荐：根据用户的观影历史和影片类型推荐
- 混合推荐：结合两种算法的推荐结果

### 后台管理
- 影片管理：添加、编辑、删除影片
- 用户管理：查看、删除用户

## 注意事项

1. 确保MySQL服务已启动
2. 确保数据库连接信息正确
3. 首次启动时会自动创建数据库表结构并插入测试数据
4. 推荐算法在用户有足够的观影和评分历史时效果更好

## 联系方式

如有问题，请联系项目维护者。