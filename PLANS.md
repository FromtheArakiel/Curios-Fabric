# Curios Fabric 26.1.2 Core 移植路线图

## 1. 目标与范围

本计划只处理 `26.1.2/` 中的 **Curios Fabric Core**。

目标：

- 以 `26.1.2/libs/curios-neoforge-15.0.1-26.1.2.jar` 的公开 API 和行为为上游基准。
- 在 Fabric 26.1.2 上实现等价的槽位、物品行为、实体库存、事件、数据包、指令、同步和渲染能力。
- 使用 `gemini-mini-2.0.0.jar` 的 Component、Capability、Event、Network、Tab、Config 和 Integration API。
- 保持 core 独立可运行，不把 Accessories、Trinkets、Forge Curios 或 NeoForge Curios 的具体桥接实现写入 core。
- 禁止仅因平台差异而制造空实现、常量返回值或不执行逻辑的空壳代码。

本计划不负责：

- 在 core 内实现具体兼容桥。
- 兼容包的打包、发布和模块元数据。
- 恢复已经移除的 EMI/REI 集成。
- 把 1.21.1 的扩展 API 原样当作 26.1.2 上游 API。

## 2. 基线资料

### 2.1 公开 API 与行为基准

```text
26.1.2/libs/curios-neoforge-15.0.1-26.1.2.jar
```

重点审核的公开类包括：

- `CuriosApi`
- `CuriosCapability`
- `CuriosResources`
- `CuriosDataComponents`
- `CuriosSlotTypes`
- `CuriosDataProvider`
- `CuriosTags`
- `CuriosTooltip`
- `CuriosTriggers`
- `CurioAttributeModifiers`
- `SlotContext` / `SlotResult` / `SlotPredicate`
- `api.type.capability.*`
- `api.type.inventory.*`
- `api.event.*`
- `api.extensions.*`
- `api.client.*`
- `api.common.loot.SetCurioAttributesFunction`

### 2.2 Fabric 基础设施

```text
26.1.2/libs/gemini-mini-2.0.0.jar
```

实际包含：

- Gemini Component Mini
- Gemini Capability Mini
- Gemini Event Mini
- Gemini Config
- Gemini Network
- Gemini Integration
- Gemini Tab
- NightConfig Core/TOML

其中 Capability Mini 包含可用的：

- `CapabilityKey`
- `CapabilityRegistry`
- `CapabilityProvider`
- `CapabilityProviderHandle`
- `CapabilityComponents`
- `EntityCapabilityContext`
- `ItemCapabilityContext`
- `GeminiCapabilities`

因此 26.1.2 不再以“Fabric 没有 capability 系统”为前提设计公共能力层。

### 2.3 历史实现资料

- `1.21.1/`：保留 compat 导向设计和近期行为修复的参考实现。
- `1.20.1/`：公开 API 对齐、兼容层隔离、槽位元数据、排序、Tab 和装备目标语义的历史决策来源。

历史版本只作为差异处理和行为复用参考，不能覆盖 26.1.2 上游契约。

## 3. 固定架构决策

### 3.1 公开 API 对齐原则

- 项目 API 包根保持 `dev.arakiel.curiosfabric.api`，避免与上游 Jar 形成冲突包名。
- `api/` 下的相对子包、类名、文件名和公开方法语义与 26.1.2 NeoForge Curios 对齐。
- NeoForge 专属类型使用 Fabric/Gemini 等价类型替代，但方法名和语义保持一致。
- 不允许用空方法实现上游公开签名。
- 上游新增的公开类型必须进入 API 对齐清单，而不是只修复当前能编译到的类。

### 3.2 Core / Compat 边界

Core 可以理解：

- 原生 `curiosfabric` 数据；
- 通用外部来源元数据；
- 通用槽位/标签/名称/渲染贡献接口；
- 可选插件发现与健康状态。

Core 不得理解：

- Accessories 容器类；
- Trinkets slot reference；
- Forge/NeoForge Curios 的 capability 实现类；
- 任何具体 compat 模块类名。

具体兼容桥全部留给后续独立的 `curiosfabric-compat` 工程。

### 3.3 数据命名空间

Core 原生数据继续使用：

```text
data/<namespace>/curiosfabric/slots/<slot-id>.json
data/<namespace>/curiosfabric/entities/<file>.json
```

Core 不从 `curios/slots` 或 `curios/entities` 读取数据。上游 `curios/` 目录只能由未来的
Curios 兼容桥注册。

因此 `CuriosDataProvider` 必须输出 `curiosfabric/`，即使 26.1.2 上游 Jar 使用 `curios/`。
这是本项目明确保留的命名空间决策。

该决策只约束**数据目录和项目原生 Item Tag**，不自动改变公开 API 中必须与上游一致的能力 ID。
数据命名空间与 API resource/capability ID 分开评审。

### 3.4 Gemini Component 是状态存储

持久状态继续由 Gemini Component 持有：

```text
curiosfabric:inventory
```

Entity 上的 `CurioInventory` 是槽位、堆栈、modifier、缓存和失效物品列表的唯一持久数据源。

Component 负责：

- NBT 读写；
- 玩家重生复制；
- 实体生命周期；
- 客户端/服务端同步基础能力；
- 组件查找。

不得为 Capability 另建一份并行库存状态。

### 3.5 Gemini Capability 是发现与访问层

固定采用“Component 存储、Capability 暴露”的结构：

```text
CurioInventory Component
        │
        ├── Capability: curiosfabric:inventory
        ├── Capability: curiosfabric:item_handler
        └── Capability: curiosfabric:item
```

职责划分：

| Capability | 上下文 | 返回类型 | 用途 |
|---|---|---|---|
| `curiosfabric:inventory` | Entity | `ICuriosItemHandler` | 完整 Curios 库存视图 |
| `curiosfabric:item_handler` | Entity | loader-neutral item handler / `ItemStorageView` 适配器 | 装备栏传输视图 |
| `curiosfabric:item` | Item Stack context | `ICurio` | 物品的 Curios 行为视图 |

实现要求：

- 使用 `CapabilityRegistry` 注册 provider，不使用仅含静态 getter 的伪 capability。
- `CapabilityComponents.entity(...)` 用于从 `CurioInventory` component 派生实体库存视图。
- Item capability 根据 `ItemStack` 和注册的 `ICurioItem` 解析行为，不缓存第二份持久数据。
- `ItemCapabilityContext` 必须传入当前 stack、wearer 和 slot context 信息。
- Capability provider 返回的视图必须把修改委托回组件库存和标准 Curios 操作。
- `CuriosCapability` 可以保留 Fabric 公共门面和稳定 ID，但其实现必须委托 Gemini Capability/Registry。
- Capability ID 与公共资源 namespace 均使用本项目命名空间，即 `curiosfabric:inventory`、
  `curiosfabric:item_handler`、`curiosfabric:item`、`curiosfabric:attribute_modifiers` 和
  `assets/curiosfabric/`。上游 `curios` namespace 只由独立 compatibility 模块处理。
- 不劫持 `GeminiCapabilities.ITEM_STORAGE` 作为 Curios 的主身份。需要通用传输兼容时，可额外提供适配 provider，但 canonical ID 仍是 `curiosfabric:*`。
- `CurioInventory` 的 Fabric Entity Component key 可以继续保持内部存储键 `curiosfabric:inventory`；Capability ID 与 Component key 不混用。

### 3.6 Gemini 模块职责

| Gemini 模块 | 在 Curios 中的用途 |
|---|---|
| Component | 实体库存持久化、复制、恢复 |
| Capability | inventory/item_handler/item 的发现和 provider |
| Event | Curios 事件门面、服务器生命周期与玩家事件 |
| Network | 所有 C/S 数据包通道 |
| Tab | 共享背包 Tab 系统 |
| Config | common/server/client 配置 |
| Integration | 可选模组与集成发现 |

### 3.7 保留的历史 compat 导向设计

以下内部设计继续保留：

- 显式 order、source tier 和无显式 order 的稳定排序。
- runtime slot ID、mapping ID、slot source 元数据。
- source-aware 名称、图标、翻译与标签解析。
- 动态槽位发现、合并、保留、清理和刷新。
- 通用扩展点与资源依赖声明。
- 客户端 Tab 系统。
- 1.20.1 修复后采用的固定映射打开链路。
- `maxSlotsPerPage = 24`。
- 动态槽位变化时保持选中 Tab、避免闪动及误删顶部 Tab。
- 普通槽优先于通用 `curio` 槽的装备目标语义。
- 不改变槽位展示顺序来影响装备目标。

这些元数据和扩展点不要求在公共 API 中额外暴露，公开面仍以 26.1.2 上游为准。

### 3.8 装备目标语义

Shift-click：

```text
普通槽合并
→ 普通空槽
→ 通用槽合并
→ 通用空槽
```

右键/使用装备同样优先普通兼容槽，通用 `curio` 槽只作后备。

### 3.9 集成范围

- 仅保留 JEI 可选集成。
- 不恢复 EMI、REI 集成。
- 不重新引入 `basic-math`。
- 复制自 1.21.1 的 REI/EMI 入口、源码和依赖必须在整理阶段删除。

### 3.10 防止平台空壳

每个因平台差异无法直接复用的方法必须满足至少一项：

- 委托给真实 Fabric/Gemini 实现；
- 通过明确的数据转换实现等价语义；
- 调用兼容桥完成上游行为；
- 如果确实无对应行为，明确移除该平台专属方法，而不是保留假返回。

## 4. 当前源码基线已知差距

开始移植前必须承认当前 `26.1.2/src` 仍是从 1.21.1 复制出的未完成基线。

已知差距：

- 仍使用大量 `ResourceLocation`，而 26.1.2/Gemini 已使用 `Identifier`。
- 客户端仍引用旧 `GuiGraphics` 路径，Gemini Tab 2.0.0 使用 `GuiGraphicsExtractor`。
- `CuriosDataProvider` 仍输出 `curios/`，未同步 `curiosfabric/` 修复。
- Loot Function 的 `replace` 行为尚未同步 1.21.1 的修复。
- `CuriosCapability` 仍主要依赖静态方法，尚未注册 Gemini Capability provider。
- 已复制回 REI/EMI 插件，与既定集成范围冲突。
- 构建脚本缺少 ModMenu 等 1.21.1 中已有的编译资源。
- 尚未覆盖 26.1.2 上游新增或变化的公开 API、Data Component、Slot Type、事件和 Loot Builder。
- Gemini Mini 是 JiJ 聚合包，当前普通 `implementation files(...)` 不能保证内层模块类进入编译期 classpath。

## 5. 路线图

### Phase 0：冻结基线与建立对照表

任务：

- 对 `26.1.2/src/main/java/dev/arakiel/curiosfabric/api` 生成文件清单。
- 对 26.1.2 NeoForge Curios Jar 的公开包、类和方法生成清单。
- 建立三列映射：
  - 上游类/方法；
  - Curios Fabric 对应物；
  - 平台替代方式或待处理状态。
- 标记：
  - direct；
  - Fabric adapter；
  - Gemini Capability/Component；
  - 仅 compat；
  - 无对应实现。

验收：

- 所有公开 API 都有明确状态，不存在未分类项。
- “无对应实现”项必须附原因，不能默认为空实现。

### Phase 1：同步 1.21.1 近期修复作为样本

先同步以下已验证修复，使 26.1.2 代码保留正确行为模型：

- `CuriosDataProvider` 输出 `curiosfabric/slots` 和 `curiosfabric/entities`。
- 1.21.1/26.1.2 Loot Function 的 `replace`：
  - `true` 清空现有 `CurioAttributeModifiers` 后写入；
  - `false` 保留旧修改器并追加；
  - 未填写时采用目标版本 Codec 默认值。
- source-aware 槽位翻译和手套类兼容 Tooltip 修复。
- 动态槽位变更时的 Tab 协调：
  - 不闪动；
  - 不误删顶部 Tab；
  - 选中 Tab 在仍存在时保持。
- shift-click / use equip 的普通槽优先语义及测试。
- `maxSlotsPerPage = 24`。
- 删除复制带入的 EMI/REI 入口与源码，只保留 JEI。

此阶段以更新行为和测试样本为主；如果 26.1.2 类型迁移尚未完成，不把暂时不能编译误判为逻辑失败。

验收：

- 上述修复在 26.1.2 源码中都有唯一对应实现。
- 不存在“1.21.1 已修复但 26.1.2 复制代码重新引入旧缺陷”的情况。

### Phase 2：修复工具链和 Gemini 依赖可见性

任务：

- 确认 Gemini Mini 内层模块如何进入编译期 classpath。
- 不依赖普通 JAR 自动展开 JiJ；采用明确方案：
  - 将所需内层模块拆到 `libs/dev/` 作为编译依赖，或；
  - 使用 Loom 支持的模块依赖流程并有验证结果，或；
  - 生成仅供编译的扁平聚合 Jar。
- 外层 `gemini-mini-2.0.0.jar` 继续负责运行时 JiJ。
- 补齐 26.1.2 构建所需的非 Gemini 可选依赖：
  - ModMenu `compileOnly`。
  - JEI `compileOnly`/版本反查依赖。
- 不增加 REI、EMI、basic-math。
- 确认 `fabric.mod.json`：
  - id、version、Minecraft、Loader、Java、Gemini 依赖；
  - `gemini:components-entity` 入口；
  - `curiosfabric` entrypoint；
  - JEI 入口；
  - 不再声明 REI/EMI。

验收：

- 干净环境下 `compileJava` 能看到所有 Gemini 模块类。
- 构建产物声明正确，Gemini mini 内层模块运行时只加载一份。
- 无重复类、无缺失 mod、无 `NoClassDefFoundError`。

### Phase 3：完成 Minecraft 26.1.2 类型和资源迁移

任务：

- `ResourceLocation` 迁移到 `Identifier`。
- `Identifier.fromNamespaceAndPath`、`Identifier.parse` 等写法按 26.1.2 类型调整。
- 客户端 GUI 迁移到 `GuiGraphicsExtractor` 和 26.1.2 Screen/Slot 渲染接口。
- `ICuriosItemHandler` 中 NeoForge `ValueIOSerializable` 的语义用本地适配接口保留，不复制 NeoForge 类型。
- Data Component、Stream Codec、保存/加载签名对齐 26.1.2。
- 清理旧映射名和 1.21.1 helper 类型。

验收：

- 源码不再引用已经失效的 1.21.1 Minecraft 类型。
- 所有资源路径使用 `Identifier`。
- 编译错误中不再有批量类型迁移问题。

### Phase 4：公开 API 对齐 26.1.2 NeoForge Curios

任务：

- 审核 `CuriosApi`：
  - `getCurioOrNull`
  - `getCuriosInventoryOrNull`
  - 槽位/实体/物品查询
  - attribute modifier API
  - `getSlotId`
- 实现或对齐：
  - `CuriosResources`（公开 API 资源和项目原生数据/Tag 均走 `curiosfabric`）
  - `CuriosDataComponents`
  - `CuriosSlotTypes`
  - `CuriosSlotTypes.Preset`
  - `CuriosCommonHooks`
  - `CuriosDataProvider` 的 tag builder
  - `SetCurioAttributesFunction` 公共 Builder/Modifier API
  - `ICuriosMenu`, `ICurioSlot`, `SlotTypePredicate`
- 对齐 `ICurioItem`：
  - `onStateChange`
  - `getDefaultCurioAttributeModifiers`
  - 1.21.1/26.1.2 的 `getLootingLevel` LootContext 签名
- 对齐 `ICuriosItemHandler.loadDatapacks` 等新方法。
- 对齐事件：
  - `CurioChangeEvent` 的新的继承/子类结构；
  - equip/unequip、attribute、drop、slot modifier 事件。
- 对齐 `api.extensions` 和 `api.client`。

验收：

- API 差异清单中每一项都有实现或明确的上游平台不可表达说明。
- 所有公开类、文件名和方法名与上游相对结构一致。
- API 中不增加具体 compat 类型。

### Phase 5：Gemini Capability 与库存实现

任务：

- 在 `CuriosFabricEntityComponents` 保持 `curiosfabric:inventory` component 注册。
- 在初始化阶段向 Gemini Capability Registry 注册：
  - entity inventory provider；
  - entity item-handler provider；
  - item-stack curio provider。
- `CuriosCapability` 的 public facade 和 ID 与 provider 保持单一映射。
- `CuriosApi.getCuriosInventory` 与 capability lookup 返回同一库存语义。
- 对不存在槽位的实体返回 `Optional.empty()`。
- 对非 Curio 物品返回 `Optional.empty()`。
- Provider 不能在查询时创建第二份 `CurioInventory`。
- 重新加载、重生和客户端同步后 capability 仍指向当前实体组件。

验收：

- Gemini Registry 中能查到三项 Curios capability。
- 通过 Gemini Capability、`CuriosCapability`、`CuriosApi` 三种入口读取的是同一状态。
- 修改返回的 handler 后，实体保存、重载和同步结果一致。
- 清除或更换实体组件时不存在陈旧 provider 引用。

### Phase 6：数据加载、数据生成与 Loot

任务：

- Slot/Entity 数据继续只从 `curiosfabric/` 加载。
- 保留 `CuriosDataProvider` 原生路径与 `curiosfabric` tag 输出。
- 对齐 26.1.2 上游数据类结构和 Builder API。
- 修复 `copySlot`/`copyEntities` 是否共享可变 builder 的行为，测试独立生成。
- Fabric resource conditions 在 26.1.2 中按 Fabric API 当前接口实现。
- Loot Function：
  - 对齐上游 Builder/Codec；
  - 保留 `replace` 正确语义；
  - 验证 slot attribute、多个 slot 的随机选择和稳定 ID。

验收：

- DataGen 产物全部位于 `curiosfabric/`。
- `replace: true/false` 对已有组件分别执行替换和追加。
- core 不扫描上游 `curios/`。
- 无条件的 slot/entity 数据可加载，失败条件不会落到另一侧。

### Phase 7：Gameplay、指令和事件总线

任务：

- Curios Event 门面通过 Gemini Event 分发。
- 装备/卸下、变化、属性、掉落、槽位 modifier 更新事件真实触发。
- 继承上游完整行为：
  - 装备权限与 validator 顺序；
  - attribute modifier 计算；
  - 死亡掉落与保留；
  - 动态 slot modifier 与缩容；
  - 右键装备与 shift-click。
- 指令对齐目标版本：
  - list/set/add/remove/clear/drop/reset/replace。
- `replace` 始终是精确栈替换。

验收：

- 接口测试/单元测试覆盖装备、卸下、刷新、容器操作与事件顺序。
- 命令输出和实际操作结果与上游语义一致。
- 事件监听可在 Gemini Event 总线正常注册和解除。

### Phase 8：客户端、Tab、渲染和固定映射

任务：

- 保留 Gemini Tab 集成与 Curios Tab Screen。
- 保留固定映射打开链路，确保人物模型旁按钮和 Tab 都能打开同一库存。
- 界面打开时正常压暗背景。
- 动态槽位变化时：
  - 不闪动；
  - 不丢失顶部 Tab；
  - 页数按 24 槽位分页重新计算；
  - 选中 Tab 稳定。
- 迁移 `ICurioRenderer` 到 26.1.2 渲染 API。
- 保持槽位图标、玩家渲染、Tooltip 和 source-aware 名称各自独立。

验收：

- Tab 与模型旁按钮均可用。
- 0→有槽位→0 的变化不留下坏状态。
- 24/25 个槽位的分页边界正确。
- 渲染、Tab、页面切换和背景遮罩无回归。

### Phase 9：Core 扩展边界与兼容预留

任务：

- 保留 source metadata、mapping ID、扩展数据目录、标签关系和资源依赖接口。
- 保证这些接口不引用任何具体 compat 模块。
- 为未来的独立 `curiosfabric-compat` 留下：
  - 槽位来源；
  - 外部名称解析；
  - 通用 item behavior 贡献；
  - 通用 renderer 贡献；
  - 外部资源目录注册。
- Core 在没有 compat 的情况下保持完整功能。

验收：

- 删除 compat 工程后，core 仍能启动、加载数据、打开 UI、装备物品和执行指令。
- Core 依赖图中不存在 Accessories、Trinkets、Forge/NeoForge Curios 类。

### Phase 10：完整验证与发布前审查

必须执行：

- `compileJava`
- `test`
- `build`
- 单独运行 26.1.2 服务端
- 在能启动客户端的环境运行客户端 smoke test
- 静态扫描空壳方法
- 静态扫描旧类型和旧命名空间
- API 对照表复核

## 6. 成功条件 / 验收标准

### 6.1 构建

- 使用 Java 25、Fabric Loader 0.20.1、Minecraft 26.1.2 构建成功。
- Gemini 只加载 `gemini-mini-2.0.0` 所需模块，无重复类。
- `fabric.mod.json` 依赖、入口和 mixin 配置完整。

### 6.2 API

- 相对包结构、类名和文件名与 26.1.2 NeoForge Curios 的公开面一致。
- 所有上游公开方法均有真实实现或明确的 Fabric 等价适配。
- 不存在平台导致的空方法或无行为返回值。
- NeoForge 专属类型只出现在“上游对照记录”中，不进入 Fabric core 实现。

### 6.3 Capability 与持久化

- Gemini Capability Registry 能发现 inventory、item handler 和 item capability。
- Capability ID 使用项目 namespace：`curiosfabric:inventory`、`curiosfabric:item_handler`、
  `curiosfabric:item`。
- Capability 查询返回的是组件库存/行为的视图，不是第二份存储。
- 玩家死亡、重生、换维度、重载世界后状态正确。
- `CuriosApi`、`CuriosCapability`、Gemini Capability 三种入口行为一致。

### 6.4 数据

- 原生数据与 DataGen 只写 `curiosfabric/`。
- core 不加载 `curios/`，除非未来独立 compat 显式注册。
- Slot、Entity、Tag、Condition、Icon、Translation 和 Loot 均可被 26.1.2 正确读取。
- Loot `replace: true` 清除旧 Curios modifier；`replace: false` 追加。

### 6.5 游戏行为

- 装备、卸下、tick、属性、同步、掉落、动态槽位和重载行为与目标上游一致。
- Shift-click/use equip 遵守普通槽优先序列，展示顺序不变。
- 指令与上游目标版本行为一致。

### 6.6 客户端

- Tab 系统和固定映射打开链路正常。
- 人物模型旁按钮可用。
- 背景遮罩正确。
- 动态槽位变化不闪动、不丢失顶部 Tab。
- 槽位渲染、玩家模型渲染和 Tooltip 均正常。

### 6.7 架构洁净度

- Core 可脱离 compat 单独运行。
- Core 不引用具体桥接实现。
- 代码只保留 JEI 可选集成，不含 EMI/REI/basic-math。
- 不包含 1.21.1 遗留复制代码、旧映射名确定无残留。

### 6.8 测试覆盖

至少覆盖：

- 槽位加载和合并；
- 实体槽位分配；
- 库存读取与写回；
- Gemini Component 持久化；
- Gemini Capability 查询；
- attribute 与 slot modifier；
- loot replace；
- equip target priority；
- 动态容量变化与 Tab 协调；
- 重载、重生和同步；
- 指令替换语义；
- source-aware 命名。

## 7. 风险与处理

### Gemini JiJ 编译可见性

`gemini-mini-2.0.0.jar` 外层不含 event/component/network/tab 的平铺类。构建方案必须显式保证
这些内层模块进入编译 classpath，不能只验证运行时 JiJ。

### NeoForge 类型无法直接表达

`ResourceHandler<ItemResource>`、NeoForge Event、NeoForge Capability 等类型不能进入
Fabric core。采用 Gemini `ItemStorageView`、Gemini Capability 和 Curios 自己的 loader-neutral
接口，保持行为而不是强复制上游类。

### 上游与项目数据命名差异

26.1.2 上游可能使用 `curios/` 数据，但本项目明确使用 `curiosfabric/`。Core 保持本项目命名；
未来兼容桥负责上游映射。

### 源码来自复制快照

`26.1.2/src` 中的旧类型、旧路径和旧集成不能代表目标设计。所有结论以 26.1.2 上游 Jar、Gemini 2.0.0
API 和本计划为准。

## 8. 完成定义

当以下条件同时满足时，26.1.2 core 移植视为完成：

- 构建、测试和服务端运行通过。
- 客户端 Tab、固定映射、渲染和动态槽位行为通过 smoke test。
- 公开 API 对照表无未解释缺失。
- Gemini Component + Capability 成为真实库存架构，而不是附加 facade。
- Core-only 安装可独立工作。
- 源码中没有平台空壳、具体 compat 引用、旧命名空间和已废弃集成残留。
