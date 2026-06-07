# AI Life Assistant

AI Life Assistant 是一个面向个人生活管理的全栈项目，包含后端服务、Web 管理页面和 Android 客户端骨架。项目可以把用户输入的文字、文档、图片、PDF 等内容交给大模型分析，自动提取待办、日程和账单，并写入系统数据库；Android 端还可以把后端返回的日程写入手机系统日历。

## 已实现功能

- 用户系统：注册、登录、JWT 鉴权、个人信息接口
- 待办管理：新增、查询、完成、删除待办
- 日程管理：新增、按日期查询、删除日程
- 账单管理：新增账单、月度收支统计、分类统计
- AI 聊天助手：保存会话，支持 DeepSeek 大模型回复
- 智能导入：分析文字、图片、PDF、Word、Excel、TXT 等内容
- OCR 识别：图片和扫描版 PDF 支持中英文文字识别
- 自动写入：从 AI 分析结果中自动创建待办、日程和账单
- Web 页面：通过 Nginx 访问静态管理页面
- Android 客户端：登录、导入内容、上传文件、写入手机系统日历
- Docker Compose：一键启动 MySQL、Redis、Qdrant、后端和 Nginx

## 项目结构

```text
ai_assistant/
├── life-assistant-backend/       # Spring Boot 后端 + Web 静态页面 + Docker Compose
│   ├── src/                      # Java 后端源码
│   ├── frontend-dist/            # 静态 Web 前端
│   ├── sql/                      # 数据库初始化脚本
│   ├── nginx/                    # Nginx 配置
│   ├── docs/                     # API 测试文件
│   ├── docker-compose.yml
│   └── README.md
├── life-assistant-android/       # Android 客户端骨架
│   ├── app/
│   └── README.md
└── README.md                     # 当前总说明文档
```

## 技术栈

后端：

- Java 17
- Spring Boot 3.3
- MyBatis-Plus
- MySQL 8
- Redis 7
- Qdrant
- Apache Tika
- Apache PDFBox
- Tesseract OCR
- DeepSeek Chat Completions API

前端：

- 原生 HTML / CSS / JavaScript
- Nginx 静态资源服务和 API 反向代理

Android：

- 原生 Android Java
- Android Calendar Provider
- 文件选择和上传

## 快速启动

进入后端目录：

```bash
cd life-assistant-backend
```

复制环境变量示例文件：

```bash
copy .env.example .env
```

编辑 `.env`，填入自己的 DeepSeek API Key：

```text
DEEPSEEK_API_KEY=your-api-key
DEEPSEEK_BASE_URL=https://api.deepseek.com
DEEPSEEK_MODEL=deepseek-v4-pro
```

启动全部服务：

```bash
docker compose up -d --build
```

服务启动后访问：

```text
Web 页面：http://localhost/
后端 API：http://localhost:8080/api
Nginx API：http://localhost/api
Knife4j：http://localhost:8080/doc.html
Swagger UI：http://localhost:8080/swagger-ui.html
Qdrant：http://localhost:6333
```

如果镜像已经构建过，只需要重启：

```bash
docker compose up -d
```

## 默认端口

```text
Nginx / Web：80
后端：8080
MySQL：3307 -> 容器内 3306
Redis：6379
Qdrant：6333 / 6334
```

本机连接 MySQL：

```text
Host: 127.0.0.1
Port: 3307
User: root
Password: 123456
Database: life_assistant
```

## 智能导入说明

Web 页面打开“导入”页，可以使用两种方式：

- 文字分析：粘贴一段自然语言，让 AI 提取待办、日程、账单
- 文档/图片分析：上传 PDF、Word、Excel、TXT、图片等文件

后端接口：

```text
POST /api/import/analyze-text
POST /api/import/analyze-file
```

处理流程：

```text
用户输入/上传文件
-> Tika 提取文本
-> 图片或扫描 PDF 走 Tesseract OCR
-> DeepSeek 分析结构化 JSON
-> 自动写入待办、日程、账单
```

普通 PDF 会优先提取内嵌文字。如果 PDF 是扫描件，或提取出来的文字太少，后端会把 PDF 前 8 页渲染成图片并执行 OCR。

注意：OCR 识别准确率依赖图片清晰度。日程必须有明确开始和结束时间；如果只识别到开始时间，系统会给出 warning，不会强行创建不完整日程。

## 聊天助手说明

助手支持普通对话，也支持通过明确指令创建数据：

```text
待办: 买菜 2026-06-06T18:00
日程: 项目复盘 | 2026-06-06T20:00 | 2026-06-06T21:00 | 线上
支出: 餐饮 38.5
收入: 工资 12000
```

普通聊天会调用 DeepSeek。写数据库的动作目前使用明确指令或智能导入结果执行，避免普通闲聊误创建数据。

## Android 客户端

Android 工程位于：

```text
life-assistant-android/
```

当前客户端骨架支持：

- 登录/注册
- 文字智能导入
- 选择图片、PDF、文档并上传分析
- 将后端返回的日程写入手机系统日历

模拟器访问电脑本机后端时使用：

```text
http://10.0.2.2
```

真机访问时，需要把后端地址改成电脑局域网 IP，例如：

```text
http://192.168.1.20
```

同时需要确认电脑防火墙允许手机访问 80 端口。

## 本地开发

只启动依赖服务：

```bash
cd life-assistant-backend
docker compose up -d mysql redis qdrant
```

本机运行后端：

```bash
mvn spring-boot:run
```

如果本机运行后端，并且 MySQL 使用当前 compose 端口，需要设置：

```text
MYSQL_PORT=3307
```

## API 测试

接口测试文件：

```text
life-assistant-backend/docs/api-test.http
```

测试流程：

1. 调用注册或登录接口。
2. 复制返回的 `data.token`。
3. 填入测试文件中的 `@token`。
4. 调用待办、日程、账单、聊天、智能导入等接口。

## 安全说明

- 不要把真实 `.env` 提交到 GitHub。
- 当前 `.gitignore` 已忽略 `.env`、`target/`、`build/`、`.gradle/` 等文件。
- `docker-compose.yml` 中的 MySQL 密码和 JWT Secret 是本地开发默认值，生产环境必须修改。
- DeepSeek API Key 应通过环境变量或 `.env` 注入，不要写死在源码中。

## 常见问题

### 上传 PDF 出现 HTML 或 JSON 解析错误

通常是上传文件超过网关限制。当前 Nginx 已配置：

```text
client_max_body_size 50m
```

Spring Boot 也配置了 50MB 上传限制。如果仍然失败，检查文件大小和 Nginx 日志。

### 图片或扫描 PDF 没识别出文字

可能原因：

- 图片太模糊
- 字体太小
- 光线不均匀
- PDF 页面超过当前 OCR 页数限制
- 文件不是中文简体或英文

可以换清晰图片，或在“补充说明”里补充关键信息。

### GitHub 上没有 API Key

这是正常的。真实 `.env` 被忽略，不会上传。仓库中只保留 `.env.example` 作为配置模板。

## 后续可扩展方向

- Android UI 完善和 APK 打包
- 接入真正的视觉大模型识图
- 手机端 OCR
- 日历同步冲突处理
- 用户文件管理和历史导入记录
- RAG 知识库和长期记忆
- 生产部署脚本、HTTPS、域名和 CI/CD
