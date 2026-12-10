# Chatroom 分布式聊天室架构与开发规范（AGENTS.md）

本文档记录本项目最终落地的完整架构、代码风格、通信协议、业务规则、MongoDB 持久化、Luban 配置管理、QQ 风格前端与 Docker Desktop 集群部署方案。

> **参考规范来源**：Actor 模型、`SingletonFactory` 依赖注入、`IActorHandler`、`AbsPlayerRequestHandler`、`Cluster` RPC 封装、Ktor HTTP 注解封装、Luban 导表、`server` 统一启动入口与无 Dockerfile 的 `deploy/` 挂载部署方式均严格对齐 `E:\03_my_github\SimpleKtActor`。

---

## 1. 集群拓扑与技术选型

| 维度 | 选型与约定 |
|---|---|
| 服务端语言与构建 | **Kotlin `2.3.0`** + **JDK 21** + **Gradle `9.2.0`**（Kotlin DSL + Wrapper + `gradle/libs.versions.toml` + 国内镜像） |
| 进程拓扑（10 容器） | **1 个 `portal`** (`portal1`) + **3 个 `game`** (`game1~3`) + **1 个 `center`** (`center1`) + **3 个 `chat`** (`chat1~3`) + **Nacos `3.1.0`** + **MongoDB `5.0.14`** |
| 进程发现与通信 | Nacos 统一注册并监听全部 `NodeKind.entries`；节点间全部采用 **gRPC Unary `Ask`/`Answer`**（无 `oneof` 包装），由 `chat.common.rpc.Cluster` 统一路由 |
| 客户端接入网络 | `portal`（Ktor HTTP `GET /game`、`/games`、`/health`）分配健康 `game` -> Netty WebSocket（`/ws`）+ `WebSocketFrameCodec` + `ProtobufVarint32` + `CryptServerCodec`（RSA-1024 + AES-128/ECB/PKCS5Padding） |
| 服务端并发与代码风格 | 移植 `SimpleKtActor` 的 Actor 模型（`Actor`/`ActorGroup`/`ActorManagerService`）；每个类独立一个 `.kt` 文件；各模块根包仅含 `XxxStart.kt`；领域代码位于 `modules/<domain>/`；模块唯一对外入口命名为 `XxxService`（非 `XxxManager`）；`SingletonFactory` 依赖注入 |
| Game 3-Actor 架构 | `SessionActor`（连接/心跳/登录）-> `AccountActor`（`LoginType + loginName` 账号加载）-> `PlayerActor`（业务消息通过 `AbsPlayerRequestHandler` + `PlayerRequestRegistry` 自动扫描分发，零硬编码 `when(msgId)`） |
| Center 与 Chat 职责 | `center` 为全局单点 `CenterActor`（在线表、顶号双踢、群目录/路由、群主/管理员/群公告、私聊、好友分组、朋友圈）；`chat1~3` 水平扩展承载群聊房间，每个群独立一个 `ChatRoomActor(ChatRoomActorId(roomId))` |
| 配置管理 | **Luban**（`excel/Excels/GlobalConfig.xlsx` + `excel/导出配置.bat`），所有业务常量（大厅 ID/名称、200 条历史上限、公告/分组长度、心跳间隔等）均从 Luban 配置读取 |
| 数据持久化 | **MongoDB**（`Db`: `Counter`、`Account`、`Player`、`ChatRoom`、`ChatMessage`、`FriendProfile`、`MomentPost`），群聊与私聊各自持久化并恢复最近 **200 条** 消息，自建群与好友/朋友圈重启后自动恢复 |
| 前端客户端 | **Vue `3.5`** + **Vite `6`** + **TypeScript `5.7`** + **Pinia `3`** + **`protobufjs 7.4`**（静态导出）+ **`node-forge 1.3`**（pnpm 管理，NT QQ 桌面风格暗色界面） |
| 容器化部署 | `deploy/` 目录（**无 Dockerfile**），`deploy/run.bat` 编译 `:server:installDist` 并同步至 `deploy/data/chatserver`，复用华为云镜像直接挂载运行在 Docker Desktop 中 |

---

## 2. 仓库目录结构

```text
02_chatroom/
├── AGENTS.md                         # 本架构与开发规范
├── excel/                            # Luban 竖表配置与导出脚本
│   ├── Excels/GlobalConfig.xlsx      # 全局业务常量配置
│   └── 导出配置.bat                   # 一键导出 Java/TS/JSON 配置至 server/common 与 client/src/config
├── protobuf/                         # 客户端协议与节点间 RPC 协议
│   ├── client/                       # msgId / error / common / login / room / chat / friend.proto
│   ├── rpc/                          # center_rpc / chat_rpc / game_rpc / actor_internal.proto
│   └── 导出协议.bat                   # 将 protobuf/client/*.proto 静态导出至 client/src/proto/
├── server/                           # Kotlin + Gradle 9.2.0 多模块服务端
│   ├── common/                       # Actor 框架、SingletonFactory、Nacos、Cluster RPC、MongoDB Db、Ktor HTTP、Netty CryptCodec、Luban Config
│   ├── portal/                       # 单点入口服（PortalStart + Ktor @HttpEndpoint）
│   ├── game/                         # 接入服 x3（GameStart + Session/Account/Player 3-Actor + AbsPlayerRequestHandler）
│   ├── center/                       # 全局中心服 x1（CenterStart + CenterActor + 群管理/私聊/好友分组/朋友圈）
│   ├── chat/                         # 房间分片服 x3（ChatStart + 每群独立 ChatRoomActor + 200条历史持久化）
│   └── server/                       # 统一启动入口（chat.ApplicationKt，按 --kind=portal|game|center|chat --id=N 启动）
├── client/                           # Vue 3 + Vite + TS + Pinia（NT QQ 桌面风格客户端）
└── deploy/                           # Docker Desktop 一键部署（无 Dockerfile，10 容器编排）
    ├── docker-compose.yml            # nacos + mongodb + portal1 + center1 + chat1~3 + game1~3
    └── run.bat                       # 编译 -> 停旧集群 -> 同步产物 -> 拉起容器
```

---

## 3. 端口规划（Docker Desktop）

| 服务 | 实例 | 端口映射 | 说明 |
|---|---|---|---|
| `nacos` | `nacos` | `38848` / `38080` / `39848` | 注册中心与服务发现 |
| `mongodb` | `mongodb` | `37017` | 持久化数据库 `chatroom` |
| `portal` | `portal1` | HTTP `8080` | 分配健康 `game` 节点（`/game`、`/games`、`/health`） |
| `game` | `game1~3` | WS `8081~8083`，gRPC `9101~9103` | 客户端加密 WebSocket 接入与 3-Actor 路由 |
| `center` | `center1` | gRPC `9201` | 全局唯一中心仲裁节点 |
| `chat` | `chat1~3` | gRPC `9001~9003` | 水平扩展群聊房间分片服 |

---

## 4. 核心业务功能

1. **账号登录与顶号双踢**：采用 `LoginType + loginName` 登录，MongoDB 持久化 `Account`/`Player`；同名账号在任意 `game1~3` 重复登录时，Center 触发顶号双踢，旧连接收到 `MsgAccountLogoutPush(LogoutDuplicateConflict)`，新连接收到 `MsgLoginResp(ErrDuplicateLoginConflict)`，双方均安全断开。
2. **持久化群聊与群管理**：支持创建自定义群聊（自动轮询分配至 `chat1~3` 并持久化至 MongoDB，重启保留）；支持查看群成员列表与在线态、`群主` 任命/撤销 `管理员`、`群主/管理员` 编辑置顶 **群公告** 以及按权限等级移出群成员。
3. **群聊与 1 对 1 私聊（最近 200 条持久化）**：群聊与私聊消息均持久化至 MongoDB `ChatMessage`，重启或重登后自动恢复最近 **200 条** 历史与最近私聊会话列表。
4. **好友系统与好友分组**：支持发送/审批好友申请、删除好友、新建/重命名/删除自定义好友分组（删除分组后好友自动移回默认分组「我的好友」）及将好友在分组间移动。
5. **好友朋友圈（纯文字）**：支持发布纯文字动态、拉取仅自己与好友可见的动态流、点赞/取消点赞、文字评论、删除本人动态，全部实时推送并持久化至 MongoDB。
6. **NT QQ 桌面风格前端**：左侧导航栏（消息 / 联系人 / 朋友圈）+ 统一群聊/私聊列表 + 群公告横幅 + 可折叠群成员抽屉（群主/管理员徽章与操作）+ 好友分组树 + 朋友圈时间线。
