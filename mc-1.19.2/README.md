# 无尽贪婪 · 神性盛宴 v1.19.2-0.7.1（Minecraft 1.19.2 移植版）

一个面向 Minecraft 1.20.1 / Forge 的生存神性与反恐怖突脸模组。通过六道料理为玩家永久解锁独立神性能力（按玩家单独存档、死亡保留），包含完整针对 **Cave Horror Project 1** 类恐怖整合包的 **6 层心智护盾（反突脸）** 保护；**AvaritiaNeo 1.1.6** 为**可选软依赖**——安装时保留原无尽合成配方与装备原地升华，未安装时自动切换为纯原版配方且零报错运行。

## 安装与快速上手

1. 运行环境：**Minecraft 1.19.2**、**Forge 43.5.2**（兼容 `[43.2.0,44)`）、**Java 17**。
2. 可选联动：**AvaritiaNeo 1.1.6**（未安装时所有配方自动回退为原版替代方案，进度与数据零硬依赖）。
3. 将构建产物 `infinite-feast-1.19.2-0.7.1.jar` 放入 `mods/` 目录。联机时**服务端与所有客户端**均需安装（网络协议版本 `6`）。
4. 在创造模式专属「**无尽贪婪 · 神性盛宴**」分页即可一站式拿齐全部 **12 件物品**：`6` 道神性料理 + **寰宇支配之剑** + **无尽之盾 · 寰宇壁垒** + **无尽四件套防具**（同时亦收录于原版「食物与饮品」与「战斗用品」分页）。
5. 输入 `/divinity` 查看神性解锁数（`x/5`）、起源状态、生命上限、当前护盾/容量、复活冷却及无尽共鸣件数；按 **`K`** 键开关心智护盾（反突脸 + 回满 SAN 值），按 **`G`** 键开关「禁止排斥力场」，按 **`H`** 键开关「穿限伤 / 破锁血」，输入 `/divinity fly [on|off|toggle]` 开关创造式飞行。

## v0.7.1 现代单行数值血条

- 最大生命超过 `compactHealthThreshold`（默认 `20.0`）时，自动用固定 `81×9` 像素的**单行现代数值血条**替代原版多排堆叠红心，并固定护甲条位置不再顶飞：
  - 支持正常血红、中毒翠绿、凋零暗紫、冰冻浅青四种状态渐变配色，以及底部 `2px` 金色伤害吸收条与居中缩放精确数字（如 `240/240 (+20)`）。
  - 检测到 `colorfulhearts`、`overflowingbars`、`mantle`、`classicbar`、`rpg_hud`、`betterhealthbar` 等外部血条模组时自动让位。
  - 可在 `infinitefeast-client.toml` 的 `[hud]` 中通过 `compactHealthBar` / `compactHealthThreshold` 随时开关或设为 `0.0` 常驻启用。

## v0.7.0 单包集成完整无尽套装（内置剑 / 盾 / 四件套防具）

- **真正单包自包含**：无需再额外安装 `AvaritiaNeo`，本模组现已内置 **寰宇支配之剑**（`infinitefeast:infinity_sword`）与 **无尽四件套防具**（`infinity_helmet` / `infinity_chestplate` / `infinity_leggings` / `infinity_boots`），全部配备 4 帧 `16×64` 流光动画贴图与标准 `64×32` 穿戴 3D 护甲层贴图，永不损坏、防火耐熔岩、可附魔。
- **双模式无缝兼容**：若同时安装了 `AvaritiaNeo`，内置套装与原 `AvaritiaNeo` 套装共享全部共鸣效果、横扫/寰宇裁决技能、禁止排斥力场、穿限伤与创造飞行，互不冲突。
- **单穿 4/4 内置无尽套即可毕业机动**：无需食用起源神宴，穿齐 4 件防具同样激活**创造式飞行**、夜视、满氧气/饱食、移速 `+25%`、跳跃提升 II、步高 `+0.6`、`100%` 抗击退、免摔落与免疫环境伤害。
- **双模式合成配方与纯原版进度**：5 件新增装备均提供 `forge:conditional` 条件配方（有 Avaritia 用无尽/水晶矩阵/催化剂材料，无 Avaritia 自动用下界合金/钻石块/下界之星升级），配方进度仅触发于原版下界合金对应装备。

## v0.6.0 飞行与机动增益、可叠加生命上限与原版伤害吸收

- **起源神宴补齐类无尽套机动能力（`[divineBuffs]`）**：
  - **创造式飞行**（`abilities.mayfly`），默认开启，所有玩家可用 `/divinity fly [on|off|toggle]` 随时切换，重置神性或关闭开关时仅回收本模组授予的飞行（不影响创造/旁观模式）。
  - **持续增益**：夜视（`NIGHT_VISION`）、迅捷 II（`MOVEMENT_SPEED`）、跳跃提升 II（`JUMP`）、步高 `+0.6`（独立非持久修饰符，穿无尽靴时不重复叠加）及摔落免伤（清零 `fallDistance` 并取消摔落伤害）。
- **永久最大生命值加成可叠加**：
  - 重复食用「世界树之果」（默认每次 `+40`）或「起源神宴」（默认每次 `+180`）直接永久累加最大生命值（无需潜行），先吃果再吃起源神宴也会保留原有 `+40` 并与 `+180` 叠加；仍使用非持久属性修饰符 + `PlayerPersisted` 的 `extraHp` 存档，默认上限 `100000`。
- **原版附魔金苹果式伤害吸收黄心（`MobEffects.ABSORPTION`）**：
  - 食用生命/护盾/起源料理或触发复活时赋予原版吸收黄心（基础料理 IV 级 = `16` 点，与原版附魔金苹果一致；起源神宴 V 级 = `20` 点整排黄心），脱战后自动续满，永不覆盖更高等级的外部模组吸收效果。

## v0.5.0 穿限伤 / 破锁血与心智护盾 SAN 值恢复

- **可开关「穿限伤 / 破锁血」系统（`CapPierce`）**：默认随「起源神宴」解锁并对任意武器/枪械（含 TaCZ）生效，也支持手持「寰宇支配之剑」或「无尽之盾」独立触发，并联动剑横扫、寰宇裁决射线、胸甲星穹反伤与盾反震波。
  - 支持两档模式：
    - `CAP_BYPASS`（默认）：先走正常伤害结算，再用 `setHealth()` 补足被 `hurt()` 截断的伤害差值；
    - `DEEP_OVERRIDE`：在目标连 `setHealth()` 都锁血时，直接通过 SRG 映射的 `LivingEntity.DATA_HEALTH_ID`（`f_20961_`）强行写入目标血量。
  - 归零血量时调用 `setLastHurtByPlayer()` 与 `die(source)`，确保 Boss 正常掉落战利品与经验。
  - 严格保护友方：排除玩家、村民、`guardvillagers`、`touhou_little_maid`、已驯服宠物、同盟实体及 `capPierceBossBlacklist` 黑名单实体。
  - 快捷开关：**`H`** 键（`key.infinitefeast.toggle_pierce`）或 `/divinity pierce [on|off|toggle]`；OP 可用 `/divinity pierce mode <cap_bypass|deep_override>` 切换全局模式。
- **心智护盾软兼容「回满 SAN 值」（`SanityCompat`）**：零编译依赖反射对接 **`Sanity: Descent Into Madness`（`sanitydim`）**。
  - 心智护盾开启期间每 10 刻自动将内部理智值维持在 `0.0f`（对应 100% 清醒满 SAN），饮用「理性镇定茶」、食用「起源神宴」、潜行重吃或重新开启心智护盾时立即回满。
  - 未安装 `sanitydim` 时零报错跳过；默认恐怖命名空间同时加入 `"sanitydim"` 以驱离理智幻觉怪。
  - 网络协议升级至 **`6`**。

## v0.4.0 无尽之盾与禁止排斥力场

- **新增神器「无尽之盾 · 寰宇壁垒」（`infinitefeast:infinity_shield`）**：4 帧 `16×64` 流光动画贴图与双姿态模型（常态 / 举盾横挡）。
  - 永不损坏、360° 全向格挡并免疫斧头破盾。
  - 格挡爆发默认 `10` 格**寰宇反震波**：击退并伤害附近敌怪、弹反敌对弹幕并按比例汲取神性护盾。
  - 持有时神性护盾容量 **+25%**，举盾期间回盾速率翻倍。
- **等价交换风格可开关「禁止排斥力场」**：持有「无尽之盾」、穿戴「无尽胸甲」或食用「起源神宴」（也可在配置中开启 `repelWorksWithoutCarrier`）时自动解锁。持续以反平方推力外推附近敌怪（举盾时范围扩大至 `10` 格）并弹反敌对弹幕，玩家可随时暂停或开启，不干扰友方与掉落物。
- **双模式合成配方与纯原版进度**：
  - 安装 **Avaritia** 时：3×3 有序合成 `"IMI" / "CSC" / "ITI"`（`I`=无尽之锭、`M`=中子锭、`C`=水晶矩阵锭、`S`=原版盾牌、`T`=无尽催化剂）。
  - 未安装 **Avaritia** 时：3×3 有序合成 `"NBN" / "BSB" / "NDN"`（`N`=下界合金锭、`B`=钻石块、`S`=原版盾牌、`D`=下界之星）。
  - 配方解锁进度仅由原版盾牌（`minecraft:shield`）触发，零硬依赖。
- **快捷键、指令与 HUD 同步**：网络协议升级至 `5`，新增键位 **`G`**（`key.infinitefeast.toggle_repel`）与服务端命令 `/divinity repel [on|off|toggle]`（所有玩家可对自己切换，无需 OP）；HUD 同步显示斥力开启/暂停状态。

## v0.3.3 联机同步与冷却

- 客户端和服务端必须一起更新到 0.3.3。服务器决定心智护盾总开关及是否免喝茶，客户端保留个人开关、音量与滤镜设置。没有使用资格时，切换请求不会改写存档。
- 寰宇裁决的就绪时间保存在角色数据中。重新连接不会跳过冷却。按世界游戏刻计时，服务器停止期间不会继续计时。
- 内容相同的静默状态包会被去重，破盾、受击及复活事件仍即时发送。HUD 使用服务器同步的无尽护甲件数，换装后通常在下一秒刷新。16 种装备组合复用固定结果。
- 基础版和无尽联动版的 GameTest 运行目录分别为 build/gametest-base 和 build/gametest-neo，避免两种环境共用测试存档。

## v0.3.2 心智护盾修订

关闭游戏后，用新版替换旧版，保留原配置。联机时同步更新服务端和客户端。原有神性进度、配方、奖励箱与快捷键不变。

- 新增 10 个音效 ID，覆盖 The Obsessed、Graveyard、Arphex、Alex’s Mobs、Fathomless。在客户端配置的 `extraScareSoundIds` 中按完整小写 ID 自定义，已有 `blockedSoundPatterns` 仍有效。修正同一次音量压限可能重复计数的问题。
- `blockedPostShaders` 只匹配指定滤镜。以冒号结尾表示完整命名空间，其余条目按路径或名称子串匹配，忽略大小写。`allowedPostShaders` 优先放行。默认保留 Exposure 摄影滤镜、FancyMenu 菜单特效以及 man 的 transparency.json。
- `blockTitleFontNamespaces` 检查标题、副标题及嵌套文字继承的字体。命中时跳过当帧的原版标题层，聊天和普通字幕不受影响。同一次标题中含有正常文字时也会一并隐藏。
- 使用 Forge 的监听列表接口，登录时补查延迟注册项。查看 `/antiscare status` 中的挂载数与异常状态，并用 `/antiscare audit` 查看拦截记录。计数表示拦截动作次数，不能换算为实际惊吓次数或覆盖率。更改监听器匹配名单后请重启客户端。
- 适配范围为 Forge 1.20.1。事件总线编号和 GUI 标题读取仍依赖该版本的字段。直接渲染、绕过事件的独立音频或其他自定义路径仍有可能漏过。没有做真实恐怖包逐个场景的客户端验收。

## v0.3.1 开局奖励箱

创建新世界时打开「奖励箱」。原版物资照常生成，并追加世界树之果、中子星蛋糕、事件视界咖啡、昨日之酒、理性镇定茶、起源神宴各 1 份。每个箱子共用一套，打开过的旧箱子不会补发。吃下起源神宴可直接解锁全部神性。只想防突脸时先喝理性镇定茶即可。

只匹配 `minecraft:chests/spawn_bonus_chest`。其他模组填满箱子时可能没有足够的空位。整合包作者可用数据包覆盖 `data/infinitefeast/loot_modifiers/starter_dishes.json`，从 `items` 中删去部分料理或用空列表关闭追加。已有世界如需试用，可在有权限时执行 `/loot give @s loot minecraft:chests/spawn_bonus_chest` 获取整套奖励箱战利品。

## v0.3.0 核心更新

- **可选 Avaritia 软依赖与双模式配方**：前五道料理配方全面升级为 Forge 标准 `forge:conditional` 条件配方——检测到 `avaritia` 时使用原无尽材料配方，未检测到时自动启用纯原版替代配方；所有配方进度均改为仅触发于原版物品，杜绝无 Avaritia 整合包下的加载报错。
- **第 6 道料理「理性镇定茶」（`infinitefeast:clarity_tea`）**：零外部模组依赖、普通无序合成，饮用后永久解锁完整 **心智护盾（Clarity）** 能力；「起源神宴」亦内置完整心智护盾（兼容自动升级旧版 `v0.1`/`v0.2` 已解锁起源的玩家）。
- **针对 Cave Horror Project 1 的 6 层反突脸保护**：涵盖突脸音效静音、全屏鬼脸/覆层拦截、镜头与畸变着色器稳定、From The Fog 假崩溃拆解、贴脸怪驱离及视觉负面清除。
- **客户端热键与抓包审计工具**：新增键位 `K`（`key.infinitefeast.toggle_antiscare`）即时切换心智护盾并同步服务端，同时支持 `/antiscare audit` 抓包排查未知恐怖模组的突脸音效与覆层。
- **完整 Forge 服务端/客户端同步**：网络协议升级至 `3`，同步 `antiScareEnabled` 状态与 `EVENT_ANTISCARE_TOGGLE` 事件；`FeastCommands` 新增 `/divinity antiscare [on|off]`。

## v0.2.0 既有特性

- **防误食与潜行回满**：已解锁料理直接右键会被拦截并弹出提示；开启配置时，**潜行食用/饮用**已解锁料理可将生命与护盾回满。
- **Tooltip 实时解锁状态**：动态显示 `✔ 已解锁` / `○ 未解锁`，无尽装备同步展示升华词条与共鸣件数。
- **非持久生命修饰符**：`Attributes.MAX_HEALTH` 使用 `transientModifier` 动态维护，避免卸载残留，并自动保存/恢复 `savedHp`。
- **护盾保甲与保护期强化**：满盾完全吸收伤害时可选取消 `LivingHurtEvent`（护甲零耐久损耗）；复活保护期免伤、免甲损、免击退。
- **紧凑状态 HUD**：展示护盾条、复活就绪/倒计时、保护期、心智护盾开关状态及无尽共鸣件数。
- **智能虚空救援与流光贴图**：起源神宴跌落维度底界 `-32` 以下时自动传送回安全位置并附加缓降；`origin_feast.png` 为 4 帧 `16×64` 动画贴图。

## 6 层心智护盾（反突脸）保护明细

喝下「理性镇定茶」或食用「起源神宴」后默认开启（可按 `K` 或 `/divinity antiscare off` 随时暂停）：

| 层级 | 保护机制 | 默认配置与拦截范围 |
|---|---|---|
| 第 1 层 | **音效护盾**（`enableSoundShield`） | 静音常见恐怖突脸音效（`eyesinthedarkness`、`man`、`apollyon`、`the_knocker`、`the_obsessed`、`horror_element_mod`、`watching`、`fathomless`、`born_in_chaos_v1`、`cave_dweller` 及 `jumpscare` / `screamer` / `horror_shriek` / `stinger` 关键词），并将敌对/环境音效音量限制在 `0.85` 以下 |
| 第 2 层 | **鬼脸覆层与恐怖标题拦截**（`enableOverlayShield`） | 拦截 Forge `IGuiOverlay` 恐怖覆层、门控 MCreator `RenderGuiEvent` / `ScreenEvent` 监听器（Apollyon、Man From The Fog、The Obsessed、Fathomless、Midnight Nightmares），并屏蔽指定字体命名空间（默认 `watching`）的全屏恐怖 Title |
| 第 3 层 | **镜头稳定与后处理畸变关闭**（`enableCameraStabilizer` / `enablePostShaderShutdown`） | 归零异常镜头滚转（Roll）并平滑限制 FOV 突变；仅关闭命中拦截名单且未被放行的后处理滤镜，旁观者除外 |
| 第 4 层 | **拆解 From The Fog 假崩溃**（`defuseFromTheFogCrash`） | 将受保护玩家的 `ftf.crash` 记分板计数持续归零，阻止强制转向、标题闪烁与大量粒子造成的卡顿/假崩溃 |
| 第 5 层 | **贴脸怪驱离与假实体清理**（`enableAmbushRepel`） | 将恐怖模组命名空间实体及近身突脸怪从 `4.5` 格内推离至 `9.0` 格（可选对全部近身敌对生物生效），并清除纯突脸假实体（如 `the_knocker:knockerstalklooked`） |
| 第 6 层 | **视觉负面效果清除**（`clearVisionDebuffs`） | 心智护盾开启期间持续清除失明（Blindness）、黑暗（Darkness）与反胃（Nausea） |

## 料理与双模式合成配方

前五道基础料理在普通工作台**无序合成**（每种材料各 1 个，产出 1 个）。

| 料理 | 物品 ID | 有 Avaritia 配方 | 无 Avaritia 原版替代配方 | 首次食用/饮用效果（默认配置） |
|---|---|---|---|---|
| 世界树之果 | `infinitefeast:world_fruit` | 金苹果、超级煲、水晶矩阵锭 | 金苹果、下界合金锭、恶魂之泪、闪烁的西瓜片 | 永久最大生命 +40，恢复至满血 |
| 中子星蛋糕 | `infinitefeast:star_cake` | 蛋糕、寰宇肉丸、中子锭 | 蛋糕、钻石块、绿宝石块、铁块 | 独立护盾容量为生命上限的 2 倍，脱战 5 秒后每秒回盾 10% |
| 事件视界咖啡 | `infinitefeast:horizon_coffee` | 可可豆、蜂蜜瓶、中子素颗粒、终望珍珠 | 可可豆、蜂蜜瓶、末影之眼、哭泣的黑曜石 | 单次限伤 5%，连续 20 刻内透盾生命损失上限 15% |
| 昨日之酒 | `infinitefeast:yesterday_wine` | 时钟、不死图腾、甜浆果、无尽催化剂 | 时钟、不死图腾、甜浆果、紫颂果 | 致死回满血与已解锁护盾，保护 5 秒，冷却 180 秒 |
| **理性镇定茶** | `infinitefeast:clarity_tea` | 蜂蜜瓶、牛奶桶、金胡萝卜、紫水晶碎片（无条件） | 同左（零外部依赖） | 永久解锁完整 6 层心智护盾（反突脸），默认 `K` 键开关 |

**起源神宴**（`infinitefeast:origin_feast`）在普通 3×3 工作台按 `"IAI" / "BSD" / "ICI"` 合成（可直接食用，内置全部 5 项基础能力与心智护盾）：

| 符号 | 有 Avaritia | 无 Avaritia 原版替代 |
|---|---|---|
| `I` | 无尽之锭 | 下界合金锭 |
| `S` | 无尽奇点 | 下界之星 |
| `A` / `B` / `C` / `D` | 世界树之果 / 中子星蛋糕 / 事件视界咖啡 / 昨日之酒 | 同左 |

### 起源神宴默认数值

- 最大生命加成提升至 **+180**，护盾容量提升至最大生命的 **5 倍**（脱战 5 秒后每秒回盾 10%）。
- 伤害结算顺序：先按最大生命 **2.5%** 截断单次伤害，再按过去 20 刻 **8%** 滑动窗口预算截断，之后由护盾吸收。
- 每秒恢复最大生命的 **5%** 并按黑名单规则清除有害状态。
- 致死时回满生命与护盾，获得 **15 秒**保护期，冷却 **60 秒**，并对 **16 格**内敌对生物施加 **5 秒**强减速。
- 内置完整 **心智护盾（反突脸）**。

## 无尽装备原地升华（可选 · AvaritiaNeo）

检测到 `avaritia` 且 `enableInfinityGearUpgrade = true` 时，直接对原模组的**寰宇支配之剑**与**无尽四件套**生效：

| 装备 | 原地升华效果（默认配置） |
|---|---|
| 寰宇支配之剑 | 左键横扫附近敌对生物（半径 6 / 10 格，伤害 10000）并汲取护盾（5% / 10%）；右键释放「**寰宇裁决**」星穹射线（射程 24 格、爆裂半径 6 格、伤害 50000、冷却 60 刻）并清弹幕 |
| 无尽头盔 | 夜视、满氧气、满饱食、免疫失明与黑暗；护盾容量 **+20%** |
| 无尽胸甲 | 星穹反伤（8 格内 1000 伤害）、自动清除 4 格内敌对弹幕；护盾容量 **+40%**，回盾速率 **×1.5** |
| 无尽护腿 | 移动速度 **+25%**、免疫缓慢；护盾容量 **+20%**，限伤上限 **×0.75** |
| 无尽靴子 | **100%** 抗击退、步高 **+0.6**、免摔落；护盾容量 **+20%** |
| **4/4 无尽神域共鸣** | 回盾延迟**减半**、复活冷却 **-33%**（`×2/3`）、免疫环境伤害；总护盾容量达基础的 **2 倍** |

## 指令与快捷键参考

| 按键 / 指令 | 端 / 权限 | 说明 |
|---|---|---|
| `K`（可改键） | 客户端 | 切换心智护盾（反突脸）开关并同步至服务端 |
| `G`（可改键） | 客户端 | 切换「禁止排斥力场」开关并同步至服务端 |
| `H`（可改键） | 客户端 | 切换「穿限伤 / 破锁血」开关并同步至服务端 |
| `/divinity pierce [on\|off\|toggle]` | 服务端 / 所有玩家 | 查询或切换当前「穿限伤 / 破锁血」状态 |
| `/divinity pierce mode <cap_bypass\|deep_override>` | 服务端 / OP (2) | 切换全局穿限伤模式（温和穿限伤 / 深度破锁血） |
| `/divinity fly [on\|off\|toggle]` | 服务端 / 所有玩家 | 查询或开关起源神宴赋予的创造式飞行能力 |
| `/divinity` | 服务端 / 所有玩家 | 查询神性解锁数（`x/5`）、起源状态、生命上限、护盾、复活冷却与无尽共鸣 |
| `/divinity <target>` | 服务端 / OP (2) | 查询指定在线玩家的神性状态 |
| `/divinity reset [target]` | 服务端 / OP (2) | 重置自己或指定在线玩家的神性数据并同步客户端 |
| `/divinity grant <target> <dish>` | 服务端 / OP (2) | 授予指定玩家料理能力（支持自动补全：`world_fruit`、`star_cake`、`horizon_coffee`、`yesterday_wine`、`clarity_tea`、`origin_feast`） |
| `/divinity antiscare` | 服务端 / 所有玩家 | 查询当前心智护盾开关状态 |
| `/divinity antiscare on\|off` | 服务端 / 所有玩家 | 开启或暂停心智护盾并同步客户端 |
| `/divinity repel` | 服务端 / 所有玩家 | 查询当前「禁止排斥力场」开关状态与载体资格 |
| `/divinity repel on\|off\|toggle` | 服务端 / 所有玩家 | 开启、暂停或切换「禁止排斥力场」并同步客户端（无载体时提示解锁条件） |
| `/antiscare audit` | 客户端 | 查看最近 20 条滚动审计日志（已静音/已压限/已拦截/高音量观察音效）；`/antiscare clear` 可清空 |

### `/antiscare audit` 抓包排查指南

1. 遇到未被默认规则拦截的新突脸音效、全屏鬼脸或畸变滤镜时，直接执行客户端命令 `/antiscare audit` 查看最近 20 条滚动审计日志（含高音量非玩家观察音效 ID 与门控记录）；需要重测可先执行 `/antiscare clear`。
2. 将对应关键词或类名前缀加入 `infinitefeast-client.toml` 的 `[antiScare]` 列表中（`blockedSoundPatterns`、`blockedGuiOverlayPatterns`、`blockedRenderListenerPrefixes`），或将实体命名空间/ID 加入 `infinitefeast-common.toml` 的 `horrorEntityNamespaces` / `jumpscareDummyEntityIds`。
3. 注：From The Fog 的 `watching:watching_ui` 全屏字体标题已通过服务端清零 `ftf.crash` 拆弹拦截；客户端也会按 `blockTitleFontNamespaces` 检查标题字体。

## 配置说明

首次启动后生成两份 Forge 配置文件：
- **通用配置**：`infinitefeast-common.toml`
  - `[divinity]`：生命加成、可叠加生命参数（`enableStackableHp`、`worldFruitStackHp`、`originFeastStackHp`、`maxStackedHpBonus`）、原版附魔金苹果式伤害吸收参数（`enableVanillaAbsorption`、`absorptionDurationTicks`、`absorptionAmplifierBase`、`absorptionAmplifierDivine`、`divineAutoRefreshAbsorption`）、护盾倍率、回盾延迟与速率、单次与窗口限伤比例、起源每秒回血、复活冷却与保护期。
  - `[divineBuffs]`：起源神宴飞行与机动增益（`enableDivineFlight`、`enableDivineNightVision`、`divineSpeedAmplifier`、`divineJumpAmplifier`、`divineNoFallDamage`、`divineStepHeightBonus`）。
  - `[mechanics]`：潜行重吃、满盾免甲损、虚空救援与缓降、净化开关与 `cleanseBlacklist`、复活减速。
  - `[infinityGear]`：无尽装备原地升华总开关与各项数值。
  - `[antiScare]`：`enableAntiScare`、`antiScareWorksWithoutDish`（无需喝茶即全局生效）、`defuseFromTheFogCrash`、`clearVisionDebuffs`、`restoreSanityInClarity`（心智护盾期间持续回满 `sanitydim` 理智值）、`enableAmbushRepel`、`repelAllCloseHostiles`、`ambushRepelTriggerRange`、`ambushRepelTargetDistance`、`horrorEntityNamespaces`、`jumpscareDummyEntityIds`。
  - `[capPierce]`：`enableCapPierce`（总开关）、`capPierceMode`（`CAP_BYPASS` / `DEEP_OVERRIDE`）、`capPierceRatio`（默认 `1.0`）、`capPierceAllWeaponsWithOrigin`（起源神宴全武器生效，默认 `true`）、`capPierceMinShortfall`（默认 `1.0`）、`capPierceBossBlacklist`（豁免实体 ID 列表）。
  - `[interdiction]`：`enableInterdictionField`（排斥力场总开关）、`repelWorksWithoutCarrier`（无需载体全局生效）、`interdictionRadius`（默认 `7.0`）、`interdictionBlockingRadius`（举盾默认 `10.0`）、`interdictionForce`（反平方推力系数，默认 `1.35`）、`interdictionMaxPushSpeed`（默认 `0.85`）、`reflectHostileProjectiles`（弹反或销毁敌对弹幕，默认 `true`）、`shieldShockwaveRadius`（默认 `10.0`）、`shieldShockwaveDamage`（默认 `2000.0`）、`shieldShockwaveCooldownTicks`（默认 `10`）、`shieldBlockLeechRatio`（默认 `0.10`）。
- **客户端配置**：`infinitefeast-client.toml`
  - `[hud]`：`showHud`、`hideHudWhenIdle`、`hudOffsetX`、`hudOffsetY`、`playFeedbackSounds`、`showReviveItemActivation`、`compactHealthBar`（默认 `true`）、`compactHealthThreshold`（默认 `20.0`）。
  - `[antiScare]`：`enableSoundShield`、`maxHostileSoundVolume`、`blockedSoundPatterns`、`enableOverlayShield`、`blockedGuiOverlayPatterns`、`blockedRenderListenerPrefixes`、`enableCameraStabilizer`、`enablePostShaderShutdown`、`blockedPostShaders`、`allowedPostShaders`、`extraScareSoundIds`、`blockTitleFontNamespaces`。

## 源码构建与双模式测试

环境要求：JDK 17 与 Gradle 8.8（编译已启用 `-Xlint:deprecation` 与 `-Xlint:removal`）。

```powershell
# 完整构建与纯规则单元测试（check 依赖 rulesTest）
gradle build

# 单独运行规则逻辑测试
gradle rulesTest

# 无 Avaritia 纯原版模式 GameTest 验证
gradle runGameTestServer -x downloadAssets -x extractNatives

# 有 AvaritiaNeo 联动模式 GameTest 验证（需将自行持有的原版 AvaritiaNeo 1.1.6 JAR 放入 work/libs/avaritia-1.1.6.jar）
gradle runGameTestServer -PtestAvaritia -x downloadAssets -x extractNatives
```

构建产物位于 `build/libs/infinite-feast-1.19.2-0.7.1.jar`；集成测试类与测试结构 NBT（`FeastGameTests*`、`data/infinitefeast/structures/test.nbt`）已排除在发布 JAR 之外。
