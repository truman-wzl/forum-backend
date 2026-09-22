# 吉智论坛 · 校园智慧社区

> 面向高校师生的一体化校园论坛平台，支持广场帖、吧群社区、AI 辅助创作与数据可视化，并提供 Windows 桌面客户端。当前版本 **V1.0**。

## 功能总览

- **用户体系**：学号 / 邮箱注册登录，JWT 鉴权，邮箱验证码找回密码，头像与昵称管理，角色权限控制
- **帖子与富媒体**：广场分类发帖与吧内发帖，图片 / 视频上传，草稿自动保存跨页恢复
- **AI 创作助手**：大语言模型多轮对话写作、文本润色、帖子摘要、选题推荐，成稿一键转草稿
- **AI 配图**：通义万相文生图，生成结果自动转存本地并插入正文
- **吧群社区**：创建 / 加入吧群，板块管理，吧主 · 小吧主 · 成员三级权限，成员管理与帖子处置
- **互动**：点赞、两级嵌套评论、关注 / 粉丝、用户主页
- **个人中心**：资料、帖子、统计、设置四页，发帖 / 获赞 / 粉丝趋势图与社区贡献排行（发帖、评论、点赞、被关注四维加权）
- **管理端**：用户管理、帖子删除、分类维护、全站数据统计图表
- **桌面客户端**：Electron 封装，双击图标自动拉起后端，单实例锁，明暗双主题

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 17 · Spring Boot 3 · MyBatis-Plus · JWT · Spring Mail |
| 前端 | Vue 3 · Vite · Element Plus · Pinia · ECharts |
| 数据库 | MySQL 8（首次运行自动建表） |
| 桌面端 | Electron 31（内置静态服务器 + API 代理 + 后端自启动） |
| AI 能力 | 阿里云百炼通义千问（文本）· 通义万相（文生图） |

## 目录结构

```
├── src/main/java/com/forum/forumbackend/   后端（controller / service / mapper / entity / dto / config / common）
├── src/main/resources/                     配置与建表脚本（application.yml、sql/）
├── frontend/                               Vue 3 前端（api / stores / router / layout / views / components）
├── desktop/                                Electron 桌面壳（main.cjs / preload.cjs）
├── start-forum.ps1                         一键启动脚本（浏览器模式）
├── forum.exe / ForumLauncher.cs            Windows 启动器
└── pom.xml                                 Maven 构建
```

## 快速开始

**前置条件**：JDK 17、MySQL 8（端口 3307，存在 `forum_db` 或交由首次运行创建）、Node.js 18+。

```bash
# 方式一：一键启动（后端 + 前端，浏览器访问）
powershell -ExecutionPolicy Bypass -File .\start-forum.ps1

# 方式二：手动分别启动
.\mvnw.cmd spring-boot:run                    # 后端 :8080
cd frontend && npm i && npm run dev           # 前端 :5173

# 方式三：桌面版
cd desktop && npm i && npx electron-builder --win --dir
# 运行 desktop/release/win-unpacked/吉智论坛.exe，或双击仓库根的 forum.exe
```

私密配置（邮箱授权码、大模型 API Key）放在 `src/main/resources/application-local.yml`，主配置通过 `spring.config.import` 自动导入。

## 版权声明

© 2026 吉智论坛 · 保留所有权利
