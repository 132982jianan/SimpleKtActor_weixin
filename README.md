# SimpleKtActor_QQ（NexusChat）

基于 **Kotlin Actor 并发模型** + **Nacos** + **gRPC** + **Netty 加密 WebSocket** + **MongoDB** + **Luban 配置管理** + **Vue 3** 打造的分布式仿 NT QQ 风格聊天室。

服务端架构参考自 [SimpleKtActor](https://github.com/Luo-Xing/SimpleKtActor) 的 Actor 与微服务实践，通过 **10 容器 Docker Compose 集群**（`1 Portal + 3 Game + 1 Center + 3 Chat + Nacos + MongoDB`）完整落地分布式接入、跨节点路由、房间水平分片、持久化存储与端到端加密通信。

---

## 核心特性

- **分布式 10 容器集群架构**：`portal1` 负责健康检测与节点分配，`game1~3` 承担加密 WebSocket 接入与 `SessionActor -> AccountActor -> PlayerActor` 三层 Actor 路由，`center1` 作为全局唯一仲裁节点负责在线表/顶号/群目录/私聊/好友/朋友圈，`chat1~3` 水平扩展托管每个群独立的 `ChatRoomActor`。
- **全链路加密与顶号双踢保护**：客户端与 Game 节点采用 `ProtobufVarint32 + RSA-1024 + AES-128/ECB/PKCS5Padding` 加密通信；同名账号在任意 `game1~3` 重复登录时，由 `CenterActor` 触发顶号双踢，新旧连接均收到安全告警并安全断开。
- **持久化群聊与精细群管理**：内置常驻「公共大厅」并支持自由创建自定义群聊（自动轮询分配至 `chat1~3` 分片服并持久化到 MongoDB）；支持置顶群公告编辑、群成员在线态查看、群主任命/撤销管理员及按权限等级移出成员。
- **跨节点 1 对 1 私聊与 200 条历史持久化**：群聊与私聊消息均持久化至 MongoDB，支持离线留言，重启集群或重新登录后自动恢复最近 **200 条** 聊天记录与私聊会话列表。
- **好友系统与自定义分组**：支持发送/审批好友申请、删除好友、新建/重命名/删除好友分组（删除自定义分组后好友自动归入默认分组「我的好友」）以及跨分组移动好友。
- **好友朋友圈（纯文字）**：支持发布纯文字动态、拉取仅自己与好友可见的时间线、实时点赞/取消点赞、文字评论及删除本人动态，全部持久化落库。
- **Luban 配置驱动 + Protobuf 协议**：业务常量统一由 `excel/Excels/GlobalConfig.xlsx` 经 Luban 导出至前后端，客户端/节点间通信全部基于 Protobuf 定义。

---

## 系统架构

```mermaid
flowchart LR
    Client["Vue 3 客户端<br/>NT QQ 暗色桌面风"]
    Portal["portal1 :8080<br/>Ktor HTTP 节点分配"]
    Game["game1~3 :8081-8083<br/>Netty WS (RSA+AES)<br/>Session / Account / Player Actor"]
    Center["center1 :9201<br/>CenterActor<br/>在线表 / 顶号 / 私聊 / 好友 / 朋友圈"]
    Chat["chat1~3 :9001-9003<br/>ChatRoomActor (每群独立)<br/>群消息广播与分片持久化"]
    Nacos["Nacos 3.1.0<br/>服务注册与发现"]
    Mongo["MongoDB 5.0.14<br/>账号 / 群聊 / 200条消息 / 好友 / 朋友圈"]

    Client -->|HTTP /game /health| Portal
    Client <-->|Encrypted WS + Protobuf| Game
    Game <-->|gRPC Unary Ask/Answer| Center
    Game <-->|gRPC Unary Ask/Answer| Chat
    Center <-->|gRPC Unary Ask/Answer| Chat
    Portal -.-> Nacos
    Game -.-> Nacos
    Center -.-> Nacos
    Chat -.-> Nacos
    Game --> Mongo
    Center --> Mongo
    Chat --> Mongo
```

---

## 功能效果图展示

### 1. 分布式 10 容器集群运行状态（Docker Desktop）

通过 `deploy/run.bat` 一键编译打包并在 Docker Desktop 中挂载启动全部 10 个容器（`nacos`、`mongodb`、`portal1`、`center1`、`chat1~3`、`game1~3`），无需构建自定义 Dockerfile：

![Docker Desktop 10 容器集群运行状态](./imgs/00-docker-cluster.png)

### 2. 登录与集群节点接入

实时检测 Portal 集群健康态（`Center 1 · Chat 3 · Game 3`），支持「Portal 自动分配」与「指定 Game 节点（`game1~3`）」两种接入模式，建立连接时自动完成 RSA-1024 + AES-128 加密握手：

![登录与集群节点接入](./imgs/01-login.png)

### 3. 跨节点群聊与群管理

左侧统一聚合群聊与私聊会话列表，中间展示置顶群公告横幅、系统事件通知、跨节点实时群消息及快捷 Emoji 输入栏，右侧提供可折叠群信息与成员抽屉（展示在线绿点、`群主`/`管理员` 徽章以及私聊、设/撤管理、移出等权限操作）：

![跨节点群聊与群管理](./imgs/02-group-chat.png)

### 4. 联系人、好友申请与自定义分组

支持好友申请红点提醒与实时同意/拒绝审批、好友分组树管理（新建/重命名/删除分组与移动好友）、在线接入节点显示以及全服群聊/在线用户目录：

![联系人、好友申请与自定义分组](./imgs/03-contacts.png)

### 5. 跨节点 1 对 1 私聊

顶部展示好友在线状态、对方所在 Game 节点及所属好友分组标签，消息由 `CenterActor` 跨节点实时路由并写入 MongoDB，支持离线消息与最近 200 条历史记录自动恢复：

![跨节点 1 对 1 私聊](./imgs/04-private-chat.png)

### 6. 好友朋友圈（纯文字）

仅自己与好友相互可见的动态时间线，支持发布纯文字动态、跨节点实时点赞/取消点赞、文字评论互动及删除本人发布的动态：

![好友朋友圈](./imgs/05-moments.png)

### 7. 跨节点同名顶号双踢安全保护

当同名账号在任意 `game1~3` 节点重复登录时，`CenterActor` 立即触发双踢保护，强制断开旧连接并拒绝新连接，双方均在登录页收到清晰的安全告警提示：

![跨节点同名顶号双踢安全保护](./imgs/06-duplicate-kick.png)

---

## 技术栈

| 领域 | 技术选型 |
|---|---|
| 服务端语言与构建 | Kotlin `2.3.0` + JDK `21` + Gradle `9.2.0`（Kotlin DSL + Wrapper） |
| 并发与微服务框架 | 自研 Actor 模型（`Actor` / `ActorGroup` / `ActorManagerService`）+ `SingletonFactory` |
| 通信与服务发现 | Netty WebSocket（RSA-1024 + AES-128）+ Ktor HTTP + gRPC + Protobuf + Nacos `3.1.0` |
| 数据持久化与配置 | MongoDB `5.0.14` + Luban 配置导表（`GlobalConfig.xlsx`） |
| 前端客户端 | Vue `3.5` + Vite `6` + TypeScript `5.7` + Pinia `3` + `protobufjs 7.4` + `node-forge 1.3`（pnpm） |
| 容器化部署 | Docker Compose（挂载运行，无 Dockerfile，复用公共基础镜像） |

---

## 目录结构

```text
SimpleKtActor_QQ/
├── AGENTS.md                  # 完整架构设计与开发规范
├── README.md                  # 项目说明与功能效果图
├── imgs/                      # 功能效果图截图目录
├── excel/                     # Luban 竖表配置与导表脚本
│   ├── Excels/                # GlobalConfig.xlsx 等配置表
│   └── 导出配置.bat            # 一键导出服务端与前端配置
├── protobuf/                  # 客户端与节点间 RPC 协议定义
│   ├── client/                # 客户端业务协议（login / room / chat / friend 等）
│   ├── rpc/                   # 节点间 gRPC 协议（center / chat / game / actor）
│   └── 导出协议.bat            # 静态导出前端 TypeScript/JS 协议代码
├── server/                    # Kotlin 多模块服务端
│   ├── common/                # Actor 框架、Nacos、Cluster RPC、MongoDB、加解密、Luban 配置
│   ├── portal/                # 单点入口服（Ktor HTTP）
│   ├── game/                  # 接入服 x3（3-Actor 架构 + 自动扫描消息路由）
│   ├── center/                # 全局中心仲裁服 x1
│   ├── chat/                  # 群聊分片服 x3
│   └── server/                # 统一启动入口（--kind=portal|game|center|chat --id=N）
├── client/                    # Vue 3 + Vite + TS 客户端（NT QQ 暗色风格）
└── deploy/                    # Docker Desktop 10 容器编排与一键启动脚本
    ├── .env                   # 容器镜像与端口环境变量
    ├── docker-compose.yml     # 全集群编排配置
    └── run.bat                # 编译 -> 停旧集群 -> 同步产物 -> 拉起容器
```

---

## 端口规划

| 服务 | 容器实例 | 宿主机端口 | 说明 |
|---|---|---|---|
| Nacos | `nacos` | `38080` / `38848` / `39848` | 控制台与注册中心 |
| MongoDB | `mongodb` | `37017` | 持久化数据库 `chatroom` |
| Portal | `portal1` | `8080` | HTTP 节点发现（`/game`、`/games`、`/health`） |
| Game | `game1~3` | WS `8081~8083` / gRPC `9101~9103` | 客户端加密 WebSocket 接入 |
| Center | `center1` | gRPC `9201` | 全局唯一中心仲裁节点 |
| Chat | `chat1~3` | gRPC `9001~9003` | 水平扩展群聊分片服 |
| Client | Vite Dev | `5173` | 前端开发访问地址 |

---

## 快速启动

### 环境依赖

- **JDK 21**
- **Docker Desktop**（已启动）
- **Node.js 20+** 与 **pnpm**

### 1. 一键编译并启动后端 10 容器集群

在项目根目录或 `deploy/` 目录下执行：

```bat
cd deploy
run.bat
```

脚本会自动完成 Gradle `:server:installDist` 编译打包、同步产物与 Luban 配置至 `deploy/data/chatserver`，并通过 `docker compose up -d` 启动全部 10 个容器。等待 Nacos 与各业务节点注册就绪（约 15~30 秒）即可。

### 2. 启动前端客户端

```bash
cd client
pnpm install
pnpm dev
```

浏览器打开 `http://127.0.0.1:5173/`，确认顶部集群状态显示 **Portal 就绪 · Center 1 · Chat 3 · Game 3** 后即可输入昵称免密体验（可开启多个浏览器标签页分别指定 `game1` / `game2` / `game3` 体验跨节点群聊、私聊、好友、朋友圈与顶号双踢）。

### 3. 修改配置表或协议（可选）

- 修改 `excel/Excels/GlobalConfig.xlsx` 后，运行 `excel/导出配置.bat` 同步前后端配置。
- 修改 `protobuf/client/*.proto` 后，运行 `protobuf/导出协议.bat`（或在 `client/` 执行 `pnpm proto:gen`）更新前端静态协议代码。

---

更多架构细节与代码规范请参阅 [AGENTS.md](./AGENTS.md)。
