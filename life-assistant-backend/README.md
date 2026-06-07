# Life Assistant

基于 Spring Boot 3 的生活助手项目，当前已实现用户注册登录、JWT 鉴权、待办、日程、账单记录和月度统计，并提供一个可直接通过 Nginx 访问的静态前端页面。

## 功能

- 用户注册、登录、个人信息
- 待办事项新增、查询、完成、删除
- 日程新增、按日期查询、删除
- 账单新增、月度收支统计、分类统计
- DeepSeek 聊天助手：保存会话，普通聊天调用 DeepSeek，并通过简单指令创建待办、日程、账单
- 智能导入：从文字、图片、PDF、Word、Excel、TXT 等内容中提取待办、日程、账单并自动写入
- Docker Compose 一键启动 MySQL、Redis、Qdrant、后端和 Nginx

## 启动

```bash
docker compose up -d --build
```

如果后端镜像已经构建过，只是重启服务：

```bash
docker compose up -d
```

## 访问地址

- 前端页面：http://localhost/
- Knife4j：http://localhost:8080/doc.html
- Swagger UI：http://localhost:8080/swagger-ui.html
- 后端 API：http://localhost:8080/api
- Nginx 代理 API：http://localhost/api
- Qdrant：http://localhost:6333

## 智能导入

Web 前端打开“导入”页，可以粘贴文字或上传文档，让 DeepSeek 分析并写入待办、日程、账单。

后端接口：

```text
POST /api/import/analyze-text
POST /api/import/analyze-file
```

文档解析使用 Apache Tika，支持常见文本类文档。图片和扫描版 PDF 会通过 Tesseract OCR 识别中英文文字；普通 PDF 会优先提取内嵌文字，提取不到或文本太少时自动走 OCR。

## Android 客户端

同级目录已创建 Android 工程：

```text
../life-assistant-android
```

当前客户端骨架支持：

- 登录/注册
- 文字智能导入
- 选择文档/图片上传
- 把后端返回的日程写入手机系统日历

模拟器后端地址用 `http://10.0.2.2`，真机需要改成电脑局域网 IP。

## 数据库

Docker Compose 会在首次创建 MySQL volume 时自动执行 `sql/init.sql`。

本机连接 MySQL：

```text
Host: 127.0.0.1
Port: 3307
User: root
Password: 123456
Database: life_assistant
```

后端容器内部仍通过 `mysql:3306` 连接 MySQL，不需要改应用配置。

## 接口测试

可以使用 `docs/api-test.http` 进行接口测试。流程：

1. 调用注册或登录接口。
2. 复制返回的 `data.token`。
3. 填入 `@token = ...`。
4. 调用待办、日程、账单等需要鉴权的接口。

助手指令示例：

```text
待办: 买菜 2026-06-06T18:00
日程: 项目复盘 | 2026-06-06T20:00 | 2026-06-06T21:00 | 线上
支出: 餐饮 38.5
收入: 工资 12000
```

配置 `DEEPSEEK_API_KEY` 后，普通聊天会调用 DeepSeek；没有配置 key 时会自动回退到本地提示。创建待办、日程、账单这类会写数据库的动作仍使用明确指令执行。

DeepSeek 配置在本地 `.env` 文件中：

```text
DEEPSEEK_API_KEY=your-api-key
DEEPSEEK_BASE_URL=https://api.deepseek.com
DEEPSEEK_MODEL=deepseek-v4-pro
```

`.env` 已加入 `.gitignore` 和 `.dockerignore`，不要提交到代码仓库。

## 本地开发

只启动依赖服务：

```bash
docker compose up -d mysql redis qdrant
```

然后本机运行后端：

```bash
mvn spring-boot:run
```

如果本机运行后端，并且 MySQL 使用当前 compose 端口，需要设置：

```bash
MYSQL_PORT=3307
```
