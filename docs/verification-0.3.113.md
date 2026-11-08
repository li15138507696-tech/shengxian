# 0.3.113：主线恢复阶段特效

日期：2026-11-08。基于本轮 0.3.112 修复源码继续修改。

## 原因与修复

用户提供的三张旧效果图涉及阶段阵纹/裂光/三气流、成仙山海和高空汇聚。主线 `ClientAscensionEffects.renderWorld()` 在默认 `cinematicEffects=true` 时直接返回，导致原有阶段几何和本人后期不可达。既有 0.3.99 融合补丁独立于主线，且依赖另一底包的升空与预览 API，不能整文件覆盖到当前源码。

- 取消电影模式跳过近身阶段渲染；保留原有 `AscensionAuraMesh`、三气权重、阶段年龄和实际碎窍/灾劫冲击。电影模式近身透明度乘 0.62、本人后期强度乘 0.65，限制最多两个来源。
- 删除近身调度中另一套云体/仙窍调用。`GrandRitualRenderer` 继续独占深度捕获、大云和确认成仙后的山海异象，避免双方覆盖深度资源或重复绘制。
- 本人成仙异象恢复原近身分支对第一人称朝向的 180 度补偿；第三人称/旁观者仍使用原记录朝向。
- 补入本地阶段预览命令，预览不进入权威特效来源表，不向服务器提交动作，真实本人成仙流程优先。退出、切世界及20秒到期会清除/隐藏预览。
- 保留 0.3.111 的 J 键与最新快照修复、0.3.112 的本命蛊显示与未备妥门禁修复。

当前主线没有旧独立底包的25格视觉升空机制，本轮不引入或复制该底包的身体抬升/灾劫玩法。五个融合材质资源逐个比对与当前主线完全一致，无需再覆盖。此次恢复渲染调度，不宣称旧截图逐像素复刻或实机画面定稿。

## 验证结果

`build.ps1 -Action Build -ModVersion 0.3.113`，Java 21，退出码0。

- 核心回归：219 passed，0 failed。
- 完整编译通过，既有 API 弃用提示保留；本次本机依赖索引报告 NeoForge 21.1.259 / Minecraft 1.21.1。
- 本体催蛊钩子8项、仙蛊资源/钩子67项、六类压缩 NBT 校验及未备妥快照4种组合与初始状态通过。
- 新增 `tools/VerifyRitualRendering.java`，在完整构建中验证实际编译产物：电影模式开/关均能到达光带渲染；近身层不再捕获云体深度；大场景仍调用山海异象；本地预览不提交游戏动作或更改真实来源。
- RED：0.3.112 JAR 稳定报 `Phase aura is unreachable with cinematic=true`。GREEN：0.3.113 编译目录及最终JAR均通过。该检查是离线控制流/依赖边界检查，不模拟实际 Minecraft 帧。
- 打包校验通过，内嵌 Veil 4.5.2 指纹一致。
- 与0.3.112逐条比较JAR：384个文件逐字节相同，仅变更 `ClientAscensionEffects.class` 和版本元数据，新增 `RitualPreview` 及其 `View`；没有移除条目。服务端、网络、核心、旧UI和所有资源逐字节保持。

运行 `tools/verify-fx.ps1`，退出码0：

- RTX 5060 Laptop GPU / OpenGL 3.3，后期与阶段光带 GLSL 实际编译/链接通过。
- 8阶段、全部运行uniform、中心视线保护、强度零值和深度保护通过。
- 体积云5种内外/第一人称视角、16/24步、前景/中间遮挡、有限HDR输出通过。
- 共享阶段几何与实际shader离线渲染通过，峰值26,412个三角形顶点。
- 对照图：`build/fx-offline/ascension-rich-world-contact.png`，这是合成背景上的离线预览，非游戏截图。

产物：`build/libs/shengxian-0.3.113.jar`。

SHA256：`94dafe45b3fb5dc456108dbcae4596edf3ac4b2c9acfb0b8589f14e58407dc89`。

## 游戏内检查方式与边界

替换旧升仙JAR并重启，联机时客户端/服务端保持版本一致。客户端配置 `[visuals]` 下 `enabled=true`、`cinematicEffects=true`、`lowPerformance=false`，本人后期另需 `screenEffects=true`。低性能模式按原设计省略山海异象。

客户端本地命令：

```text
/shengxianvfx shatter
/shengxianvfx absorb
/shengxianvfx opening
/shengxianvfx forming
/shengxianvfx success
/shengxianvfx fail
/shengxianvfx clear
```

每次在玩家前方8格显示一个阶段，持续20秒，重新执行会替换本地预览；失败/裂光等几何按原阶段年龄自然消散。`prepare` 也可单独预览。此命令不会显示与旧离线图相同的假人模型，第一人称与F5视角均需游戏内确认。

本轮未启动Minecraft客户端或服务器；真实Veil bloom叠加、第一人称转向、资源重载、多人及FPS仍未验收。服务端升仙条件、风险、物品和奖励没有因预览而变更。
