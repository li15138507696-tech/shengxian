# 0.3.110 验证记录

日期：2026-11-04
基线：0.3.109（0910c69）
产物：shengxian-0.3.110.jar
SHA256：431ac1e6d0326ac1d00986dbd949a8c64c2231f488a184fb7e6a4bffc7e513e0

## 本次改动

| 项 | 内容 |
|---|---|
| 数据接口 | 新增 Capability.MODULE_APERTURE_LEDGER，声明本模组世界侧仙窍账本就位 |
| 交互动作 | ACTION_ENTER_APERTURE=6、ACTION_LEAVE_APERTURE=7，走现有动作通道 |
| UI 面板 | 新增 AperturePanelScreen，J 键打开，展示仙窍档位、面积、时间倍率、仙元、运转成本、本命蛊、三气、灾劫 |
| 交互 | 面板含「刷新」「进入仙窍」「离开仙窍」三个按钮，全部经服务端执行 |

## 关于 UPSTREAM_APERTURE_WRITE

该能力**没有被标记为已实现**。

本体确实不存在仙窍或仙元玩家字段（UPSTREAM-007），把它标成已实现等于伪造能力。本次新增的是 MODULE_APERTURE_LEDGER，明确表示「账本在本模组世界侧」，与「已写入本体字段」是两件不同的事。

因此严格模式（requireUpstreamApertureWrite=true）仍然关闭路线，这一点没有改变。

## 结果

- 全量构建通过，278 class
- 核心回归见终端输出

## 未覆盖

- 面板为纯展示加两个跳转动作，未做游戏内实机点击验证（需客户端运行）。
- 档位标签按面积区间推导，与服务端 gradeForArea 同规则，但两者是两份代码，后续改动需同步。
