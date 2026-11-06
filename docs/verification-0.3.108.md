# 0.3.108 验证记录

日期：2026-11-04
基线：0.3.107（`4fd5f70`）
产物：`shengxian-0.3.108.jar`
SHA256：`39ca1a867717efb612a3beb80cb47f8f3b79bbd699db63943b18547ee1d229de`

## 结果

| 项 | 结果 |
|---|---|
| 核心回归 | **218 项通过 0 失败**（0.3.107 为 216，新增 2 条 renqi 回归） |
| 全量构建 | 通过，278 class（+1：`HumanQiDemand`） |
| 嵌入 Veil | 4.5.2，SHA256 `e372d963…8d66` |
| 静态边界校验 | 通过 |

## 本次修复项

| 编号 | 内容 | 验证方式 |
|---|---|---|
| P0-1 | 删除死 import `QiParameters` | 编译通过 |
| P0-2 | 人气来源文案按开关分支 | 编译通过；文案为运行时输出，未做离线断言 |
| P0-3 | 档位边界 `<900万`/`>=900万` | 编译通过；既有 grade 测试通过 |
| P1-1 | 标准档速率上限归零的注释说明 | 编译通过 |
| P1-3 | `discardPrimary` 遍历全部孔位 | 编译通过；**未新增专门测试**（SessionStore 需构造完整 store，本轮未覆盖） |
| 覆盖 | 新增 `HumanQiDemand` + 2 条回归 | 218 项通过 |

## 未覆盖项（遗留）

- `discardPrimary` 多孔位遍历仅有编译保证，无回归断言。
- `AscensionLifecycleService` 的收束门槛（demand）属服务端层，离线不可测。
- 审查中撤回的 P1-2（静默 catch）无需修复：`update()` 失败路径经 `warn()` 输出 `Ascension post unavailable`。

## 环境事件

构建前发现本机所有 JDK 21/23/25 的 `lib\modules` 均缺失，`java`/`javac` 无法启动（`Failed setting boot class path`）。已从 Adoptium 官方 API 下载 JDK 21.0.13 解压至 `C:\Users\ADMIN\.jdks\jdk21-restored\jdk-21.0.13+9` 用于本次构建。

`build.ps1` 已加入校验：默认路径缺 `lib\modules` 时回退 `JAVA_HOME`，否则抛出可读错误。原有 `temurin-21` / `ms-21.0.9` / `corretto-23` / `openjdk-25` 仍是损坏状态，需要重装。