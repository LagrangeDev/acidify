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

## 协议 DTO 层（`internal/proto/`、`internal/json/`）定义约定

- **保持纯数据结构，禁止掺杂实用方法**：`internal/proto/` 与 `internal/json/` 下的协议 DTO 仅负责声明序列化字段与对标注释，**禁止**内置编解码函数、`companion object` 工厂/实用方法、序列化器实例（`Json` / `XML`）、解析正则、派生属性或依赖 `ServiceContext` 等业务层的逻辑；相关辅助逻辑应放到 `internal/util/`（如 `FileIdExt.kt`、`PttWaveformExt.kt`）或具体消费它的 `service` / `message` / `context` / `event` 层中。仅当底层协议封装本身带有非标准二进制头且无法直接声明为纯 Protobuf 时（如 `GroupGeneral0x2DC`），方可作为特例。
- **时间戳类字段统一使用 `Long`**：凡表示 Unix 时间戳（秒级或毫秒级）的 Protobuf 字段，即使上游 PB 定义为 `uint32`，在 Kotlin
  中也统一使用 `Long`（默认 `0L`），避免无符号 32 位时间戳溢出或 2038 年问题（`fixed32` 固定 32 位编码字段除外，因
  `@ProtoType(ProtoIntegerType.FIXED)` 在 `Long` 上会变为 `fixed64`）。
- **解码侧谨慎使用 `Boolean`**：`kotlinx.serialization.protobuf` 反序列化 `Boolean` 时仅接受 `0`/`1`，遇到其他整数会直接抛
  `SerializationException`；而 QQ/QZone 服务端（或上游 `uint32`/`bool` 兼容字段）可能下发非 `0`/`1` 的 varint。对响应/推送中存在此风险的布尔语义字段，统一使用 `Int`/`Long` 并在业务层以 `!= 0` 判真，同时加单行注释说明原因。
- **原样回传的不透明字段保留 `ByteArray`**：需要原样回传服务端的不透明嵌套 PB（如 `Elem.notOnlineImage`/`Elem.customFace` 承载的 `compatQMsg`、`FeedBase.rawUnionId`），保持字段类型为 `ByteArray`（仅在读取时按需 `pbDecode<...>()`），避免解码再重编码丢失未知字段，并加单行注释说明原因；仅用于解析的嵌套结构直接声明为对应 PB 类型即可。
- **多模式共用回包跳过冲突字段**：若同一命令在不同模式下（如 `0xfe1_2` 的 UIN/UID 模式）同一 tag 的 wire type 不同，共用响应类应显式省略冲突且业务无需读取的字段并加单行注释说明，切勿机械照搬单一模式的上游 PB。
- **对标标注**：与 Android QQ PB dump 核对过的 Protobuf `class`，在类定义开头注明对标版本与上游 PB 全名：
  ```kotlin
  // Verified against Android QQ version <version>, <YYYY-MM-DD>
  // Upstream PB: <full.package.ProtoFile$MessageName>
  ```
- **不写 KDoc**：`internal/proto/` 下的 Protobuf 类不写 KDoc（`/** ... */`），保持定义精炼，依靠清晰的 Kotlin
  字段/类名与上述对标注释表达语义和来源。

## 公开数据模型约定

- **一类一文件（Prefer one class per file）**：`acidify-core` 中 `model/`（及其子包）下的公开顶层数据类、枚举与密封接口优先按“每文件一个顶层类型、文件名与类型名一致”（`<ClassName>.kt`）组织，避免将多个顶层公开模型堆叠在同一个 `*Models.kt` 文件中。
- **从属模型收敛为嵌套类（Nested class）**：若某个模型或枚举只从属于另一个父模型（例如同时存在 `Abc` 与 `AbcXyz`，且 `Xyz` 仅在 `Abc` 中出现或仅作为 `Abc` 的专属子结构/引用/游标/枚举），应直接作为嵌套类型放进 `Abc` 内部并去掉冗余前缀（如 `Abc.Xyz`、`sealed` 子类型同理），而不单独拆为顶层文件；被多个顶层模型共享或作为独立 API 入口的模型则保持顶层一类一文件。`acidify-js-ksp` 会自动按外层到内层拼接类名（`Abc.Xyz` → `AbcXyz`）导出至 JS/TS。

## Pull Request 规范

- 提出 PR 时，如果你是 AI，务必写明自己的模型 ID（如 `gpt-6.3-astra`, `claude-opus-5-5`）和 Agent/Harness 名称（如 Codex,
  Claude Code）。
