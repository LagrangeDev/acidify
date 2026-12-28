# 仓库约定

## `acidify-core` 与 `acidify-bot` 的 API 边界

`acidify-core`（`AcidifyClient`）定位为**无状态的基础协议客户端**，`acidify-bot`（`Bot`、`BotFriend`、`BotGroup`、
`BotGroupMember`）定位为**有状态的 Bot 运行时与高层门面**。二者不追求 1:1 全量镜像，新增或修改协议能力时遵循以下边界：

- **应当暴露到 `acidify-bot` 的能力**：
    - **涉及状态或缓存联动的操作**：需要更新/失效实体缓存（好友、群、群成员、表情目录）、自动补全 `uin`/`uid`，或需要与重连状态机协作（如
      `offline()`）。
    - **与 `BotEvent` / 实体构成闭环的高频操作**：收到 `BotEvent` 后的配套处理（好友/群申请与邀请审批、好友分组管理、置顶查询、富媒体/Dataline
      下载、合并转发读取、语音转文字、内联键盘按钮点击），以及 Bot 自身账号管理（昵称/签名/头像）和通用用户信息/头像/点赞查询。
    - **事件与消息构造 DSL**：`ProtocolEvent` 应保持映射到 `BotEvent`，`OutgoingSegment` 应保持同步到
      `OutgoingMessageBuilder`。
- **保持留在 `acidify-core`（通过 `bot.client.*` 访问）的能力**：
    - **无状态的独立业务子域**：与 Bot 运行时状态无关的模块（如 `web`、`qzone`、`collections`、`groupAlbum`、以及 `faces`
      中的收藏/商城表情管理），不要为其在 `Bot` 上堆砌纯透传样板方法。
    - **底层同步与传输原语**：`sync`（由调用方自行管理游标）、`connect`/`disconnect`（由 `ReconnectSupervisor` 接管）、以及
      `@UnsafeAcidifyApi` 原始包接口。

## Protobuf 定义约定

- **时间戳类字段统一使用 `Long`**：凡表示 Unix 时间戳（秒级或毫秒级）的 Protobuf 字段，即使上游 PB 定义为 `uint32`，在 Kotlin
  中也统一使用 `Long`（默认 `0L`），避免无符号 32 位时间戳溢出或 2038 年问题（`fixed32` 固定 32 位编码字段除外，因
  `@ProtoType(ProtoIntegerType.FIXED)` 在 `Long` 上会变为 `fixed64`）。
- **对标标注**：与 Android QQ PB dump 核对过的 Protobuf `class`，在类定义开头注明对标版本与上游 PB 全名：
  ```kotlin
  // Verified against Android QQ version <version>, <YYYY-MM-DD>
  // Upstream PB: <full.package.ProtoFile$MessageName>
  ```
- **不写 KDoc**：`internal/proto/` 下的 Protobuf 类不写 KDoc（`/** ... */`），保持定义精炼，依靠清晰的 Kotlin
  字段/类名与上述对标注释表达语义和来源。

## Pull Request 规范

- 提出 PR 时，如果你是 AI，务必写明自己的模型 ID（如 `gpt-6.3-astra`, `claude-opus-5-5`）和 Agent/Harness 名称（如 Codex,
  Claude Code）。
