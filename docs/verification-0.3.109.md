# 0.3.109 验证记录

日期：2026-11-04
基线：0.3.108（`1176d1c`）
产物：`shengxian-0.3.109.jar`
SHA256：`804bf903601754816d523a4294b5d0af8132e2dc7584c14d5d8456b873ba719d`

## 本次改动

| 项 | 内容 |
|---|---|
| P1-3 遗留 | 新增 `discardPrimary` 多孔位遍历回归测试。0.3.108 对该改动只有编译保证，没有断言。 |
| P1-3 遗留 | 寿元检查频率配置化：`ascension.lifespanCheckIntervalTicks`（默认 20，范围 1–1200）。读取时强制下限 1，配置异常时回退常量 20，避免误配导致每 tick 扫描。 |

## 结果

| 项 | 结果 |
|---|---|
| 核心回归 | **219 项通过 0 失败**（0.3.108 为 218，本次 +1 为 `discardPrimary` 多孔回归） |
| 全量构建 | 通过，278 class，SHA256 与产物一致 |

## 测试补充的价值

`discardPrimary` 原先硬编码 `new ApertureKey(owner, "first")`。新测试在同一 owner 下写入 `first` 与 `second` 两个孔位，断言一次调用后 `listAll()` 为空、二次调用返回 `false`。这直接锁住了 0.3.108 的重构，防止后续又把遍历改回单键。

## 仍未覆盖

- `AscensionLifecycleService` 收束三气的门槛（`HumanQiDemand.ambientDemand`）属服务端层，离线不可测；目前只有 `HumanQiDemand` 纯函数本身有断言。
- 特效六幕成因未定位。排查入口是客户端日志中的 `Ascension post unavailable; using edge overlay`。
