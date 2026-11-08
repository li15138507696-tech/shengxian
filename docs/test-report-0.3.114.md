# 0.3.113/0.3.114 全功能测试报告

日期：2026-11-04 会话延续（实际测试时间 11-08）
服务端：NeoForge 21.1.263 / MC 1.21.1，测试世界 `world-model-test`
客户端：`shengxian-0.3.95-model-test` 实例，Photon 2.2.9 双端可用
测试方式：RCON 驱动服务端命令 + 存档文件直读 + 客户端在线登录

## 一、已通过项

| # | 功能 | 证据 |
|---|---|---|
| 1 | 离线回归 | `-Action Test` 219 passed / 0 failed；`-Action Verify` 退出码 0 |
| 2 | 门禁开放 | `/shengxian status` → 「普通升仙路线已就绪」「十绝体路线已开放」 |
| 3 | 寿元归零清记录 | `Voided the ascension record ... (record=true, custody=true)`；记录文件 1→0，`benminggu.properties` binding 2→0，实测两次 |
| 4 | 本命蛊绑定 | 五转 + 持本体蛊 → 「本命蛊已绑定：暗剑蛊 [2fecfc4b]」 |
| 5 | prepare | 阶段 PREPARING，`humanReserve=90.0` |
| 6 | shatter | BREAKING → 约 5 秒后自动 ABSORBING（shatterWaitTicks=100） |
| 7 | 纳气与比例吸收 | 三气同步增长，约 120 秒达 97/97/90（修复单位后） |
| 8 | 灾劫同一时刻只生成一只 | 存档 `tribulation.count=1`，同一时段仅一个载体 |
| 9 | 人道为 0 判死 | qi=4.1/4.1/0.0，偏差约 100%，判 FAILED（机制正确） |
| 10 | 仙窍未成形时进入被拒 | 「无法进入仙窍：Aperture not formed」 |
| 11 | 不在仙窍空间时离开被拒 | 「当前不在仙窍空间」 |

## 二、发现并已修复的缺陷

### D-1 比例吸收时长单位错位（已修，0.3.114）

`QiEngine.FILL_TICKS = 800` 把「模拟步」当成「tick」。`qiTickInterval` 默认 20，即每 20 tick 才走一步，实际耗时是设计值的 20 倍（约 13–20 分钟，而非目标 1 分钟）。

- 修法：常量改名 `FILL_STEPS = 40`，注释写明与 `qiTickInterval` 的关系。
- 验证：修复后约 120 秒从 0 到 97/97/90。
- 附带：对应回归测试改为「上界不超过 demand 本身」，不再绑定具体系数，避免每次调参都要改断言。

## 三、未修复缺陷（需决策）

### D-2 人气储备耗尽后灾劫死锁（阻断主线）

现象：`humanReserve=0.0` 后，`tribulation.0.remaining=8` 永远不递减，`ticks` 在 5→19 间循环，`tribulation.count` 恒为 1。即使把玩家传送到载体旁（距离 1 格内）、或直接 `kill` 载体实体（含 `kill @e[type=shengxian:calamity_carrier]` 杀掉 12 个），条目仍不清理。

后果：`open` 要求 `tribulations()` 为空，因此被**永久拒绝**，升仙卡死在 ABSORBING。

推测根因：灾劫结算（`advance` 递减 `remaining` 并在归零时移除条目）随纳气推进一同运行，而推进受意图/储备门控；储备耗尽后推进停止，条目无人清理。`TribulationEngine.startIfDue` 仅在 `AscensionService:212` 被调用。

影响：真实玩家只要先把人气吸满再收束，就会踩到。

候选修法：
1. 灾劫结算与纳气推进解耦，无条件按 tick 推进（推荐）。
2. `open` 守卫改为「无存活载体实体」而非「列表非空」。
3. 载体实体死亡时由 `TribulationWorldService` 主动移除对应会话条目。

### D-3 本命蛊指纹过严

现象：命令塞入的 `guzhenren:anjiangu` 无 `custom_data`，而本体镜像带 `{gc:"guzhenren:jiandao"}`，指纹不符 → 「背包中找不到与镜像一致的本命蛊物品」。

判断：本次是**测试构造问题**（未经本体初始化流程），真实玩家正常获得的蛊应带该标记。但指纹包含 `custom_data` 仍是隐患：创造模式刷出、其他模组生成的蛊会绑不上。

候选修法：指纹归一化时与已剔除的 `DAMAGE` 一并剔除 `CUSTOM_DATA`。

## 四、未能测通项

| 项 | 原因 |
|---|---|
| open → offer → form 完整成型 | 被 D-2 死锁阻断（人气吸满后无法收束）；改为人气=0 则偏差 100% 直接判死 |
| 四档福地落档 | 依赖成型结果，未达 |
| 十绝体路线 | 需重建十绝体前置，未执行 |
| 仙窍维度实际进入 | 需成型后才可进入 |
| J 键仙窍面板（0.3.110 新增） | 客户端 UI 交互未执行 |
| 特效（0.3.113 阶段渲染恢复） | 需 `/shengxianvfx` 或真实流程触发，未执行 |

## 五、环境问题（非模组缺陷）

- 本机 `temurin-21`、`ms-21.0.9`、`corretto-23`、`openjdk-25` 的 `lib\modules` 全部缺失，`java`/`javac` 无法启动。本次改用 Adoptium 官方下载的 `jdk21-restored\jdk-21.0.13+9`。
- `test-server-0.3.95\launch-client.py` 第 21 行硬编码 `temurin-21\bin\javaw.exe`，导致客户端秒退且日志为空。已改为恢复的 JDK 路径。
- 测试期间曾把 `qiTickInterval` 从 20 改为 1，导致风险以 20 倍速累积（12 秒三路齐爆 12.19）。已改回 20；该改动是调试手段，不是缺陷。
