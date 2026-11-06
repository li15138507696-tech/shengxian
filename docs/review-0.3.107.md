# 升仙 0.3.107 审查报告

审查时间：2026-11-04
范围：全项目，重点本轮 8 个提交
方式：静态扫描 + `build.ps1 -Action Verify` 全量校验，只读不改
基线：`4fd5f70`（0.3.107），HEAD 之上无未提交源码改动

## 一、健康项（先确认没问题的部分）

| 项 | 结果 |
|---|---|
| `-Action Verify` | EXIT=0，277 class，SHA256 `06ebf482…5ec74e2` 与产物一致 |
| 核心回归 | 217 条测试条目，上次运行 216 通过 0 失败 |
| 重复资产 | **0 组**（无同内容异名文件） |
| 规模 | main 161 文件 1112 KB；test 2 文件 239 KB；jar 5.05 MB（含嵌入 Veil 4.5.2） |
| 证据链 | CANON-001~014、PROJECT-001~006 齐备，本轮三个决策均有留痕 |

## 二、应修缺陷

### P0-1 死 import（AscensionLifecycleService）
- 证据：`import …QiParameters` 存在 1 处，正文 `QiParameters.` 使用 **0 处**。
- 成因：收束三气改用 `ShengxianConfig.balanceTolerance()/windowMinQi()` 后未清理导入。
- 影响：不影响编译，属残留噪声，会误导后续读者以为该处仍走模拟常量。
- 建议：删除该 import。

### P0-2 文案与配置开关不一致
- 证据：`AscensionLifecycleService.java:206` 固定输出"（人气取自本体 renqi，PROJECT-004）"，无分支判断。
- 问题：`ascension.useRenqiAsOnlyHumanQi=false` 时人气实际来自魂魄/体质/气运，界面仍宣称来自 renqi。
- 影响：玩家按错误前提规划升仙，属可感知的欺骗性提示。
- 建议：按 `ShengxianConfig.renqiOnlyHumanQi()` 输出两种文案。

### P0-3 福地档位两套判据在边界处不一致
- 证据：
  - `AscensionOutcomeService.gradeForArea`：`areaMu >= 7_000_000 && areaMu <= 9_000_000` → UPPER；`areaMu > 9_000_000` → SUPREME。
  - `ApertureFormationPlanner.gradeFor`：融合三气 `>= 40_000` → SUPREME，其面积采样区间为 `9_000_000 … 12_000_000`。
- 问题：面积**恰好 9,000,000** 且三气 ≥40000 时，落库档位是 SUPREME，界面按面积反推却是 UPPER。
- 影响：同一仙窍存在 1 亩宽的分歧带，表现为"结算提示极品、进界面显示上等"。
- 建议：改用 `areaMu >= 9_000_000`，或统一由存档档位字段驱动而非面积反推。

## 三、值得注意的结构问题

### P1-1 标准档三个速率上限成摆设
- 证据：`QiParameters.standard()` 已把 `maxAbsorbHeaven/Earth/HumanPerTick` 置 0；`QiEngine:62,64` 仍写作 `Math.max(p.maxAbsorbHeavenPerTick(), demand * 比例)`。
- 问题：标准档下左侧恒不生效，参数名存实亡；后续若有人调它们调不出任何变化。
- 建议：要么删掉这三个字段，要么在注释中明确"仅非标准档生效"。

### ~~P1-2 四处静默 catch~~ —— **本条判断错误，已撤回**

- 复核结果：这 4 处 catch 中，`117/119/121` 是 `publicMethod` 里**反射降级查找**的正常控制流（接口→父类逐层找方法，找不到就试下一条），加日志反而会刷屏。
- 第 67 行位于**已经调用 `warn(e)` 的分支内部**，只做零值兜底，无害。
- 关键：真正的失败路径（`update()` 第 38-39 行）**会**调用 `warn(exception)`，而 `warn()`（第 126 行）确实打日志：`"Ascension post unavailable; using edge overlay"`，仅首次输出。
- 结论：渲染失败**是有日志的**，"特效不出却查不到原因"不能用静默 catch 解释。此前报告把本条列为 P1 属于**未核实即下结论**，现撤回。
- 正确的排查方向：在客户端日志中检索 `Ascension post unavailable`。若该字符串存在，说明 Veil 后处理未生效；若不存在，说明帧根本没送到渲染层，问题在视觉数据链路而非渲染异常处理。

### P1-3 寿元检查的轮询成本与孔位假设
- `LifespanResetService` 每玩家每 20 tick 调一次 `UPSTREAM.inspect(player)`，每次复制快照；频率无配置项。
- `SessionStore.discardPrimary` 硬编码 `new ApertureKey(owner, "first")`；第二空窍落地后会漏清其它孔位。
- 建议：频率提取为常量或配置；`discardPrimary` 改为遍历该 owner 的全部记录。

## 四、测试覆盖偏斜（P2）

| 关键词 | 命中 |
|---|---|
| tribulation | 333 |
| Failure | 192 |
| BenMingGu | 47 |
| QiEngine | 19 |
| grade | 16 |
| lifespan / 寿元 | 2 |
| **renqi** | **0** |
| **十绝** | **0** |

- 灾劫与失败结算覆盖极厚（真实有效）。
- **renqi 映射零覆盖**：PROJECT-004 是推翻审计边界的决策，却没有任何回归锁定其数值行为。
- **lifespan 仅 2 处**：仅覆盖仓储删除，未覆盖"tick 触发清记录"这条主路径（服务端层不可离线测）。
- 全部 217 条测试集中在单个 `FrameworkTest.java`（239 KB），失败定位成本高。

## 五、文档滞后

- `README.md` 首个版本号仍是 **0.3.94**。`docs/progress.md` 首个版本号 0.3.0，正文未跟进 0.3.95~0.3.107。
- 本轮 13 个版本仅 `canon-rules.md` 有记录，缺 `docs/verification-0.3.10x.md` 系列。

## 六、结论

工程质量总体扎实：构建可重现、无重复资产、灾劫与失败域测试厚实、证据链完整且敢于把推翻审计的地方显式留痕。

但存在 3 个应修的具体缺陷（死 import、文案与开关不一致、档位边界缝隙），其中 P0-2 与 P0-3 是玩家可直接感知的。

最值得优先处理的是 **P1-2 的四处静默 catch**：它把渲染错误全部吞掉，正是"升仙六幕特效不显却查不到原因"的结构性原因——修复它之后，客户端日志才会给出真正的失败点。

本次审查未修改任何代码。

---

## 七、修复记录（2026-11-04）

### 已改（**未经编译验证**）

| 项 | 改动 | 文件 |
|---|---|---|
| P0-1 | 删除死 import `QiParameters` | `AscensionLifecycleService` |
| P0-2 | 人气来源文案按 `renqiOnlyHumanQi()` 分支输出 | `AscensionLifecycleService` |
| P0-3 | 档位边界闭合：`< 9_000_000` 归上等，`>= 9_000_000` 归极品 | `AscensionOutcomeService` |
| P1-1 | 注明标准档三个速率上限为 0、仅比例项生效 | `QiEngine` |
| P1-3 | `discardPrimary` 改为遍历该 owner 全部孔位，不再硬编码 `"first"` | `SessionStore` |
| 覆盖 | 新增 `HumanQiDemand` 纯函数（储备公式 + 需求下限），bridge 与收束逻辑复用 | 新增 `core/HumanQiDemand.java` |
| 覆盖 | 新增 2 条回归：renqi 线性映射无上限、需求下限 | `FrameworkTest` |

### 阻塞：无法编译

本机所有 JDK 21/23/25 的 `lib\modules` 均缺失（`jimage` 运行时镜像，启动必需）：

| JDK | 版本 | lib\modules |
|---|---|---|
| temurin-21 | 21.0.7 | **缺** |
| ms-21.0.9 | 21.0.9 | **缺** |
| corretto-23.0.2 | 23.0.2 | **缺** |
| openjdk-25.0.1 | 25.0.1 | **缺** |
| ms-11.0.31 | 11.0.31 | 有 135 MB |
| C:\Program Files\Java\jdk-17 | 17.0.11 | 有 120 MB |

任何 `java`/`javac` 启动即报 `Error occurred during initialization of VM / Failed setting boot class path`。仅存的完整 JDK 是 11 与 17，无法满足 `--release 21`。

同时发现用户级 `JAVA_HOME` 被设为 `C:\Program Files\Java\jdk-17`。

**因此上述代码改动全部未经编译、未经测试，不能视为已完成。** 需先恢复一个完整的 JDK 21 才能验证。

### 未做

- README / progress.md 版本更新（等编译通过后一并做，避免记录未验证状态）
- 提交（代码未验证，不宜入库）