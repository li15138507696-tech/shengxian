# 0.3.110 验收记录（2026-11-07）

## 结论

**不通过。** 核心回归、完整源码校验和交付 JAR 校验通过；新增仙窍面板存在入口与异步快照刷新缺陷。两项均经源码和交付 JAR 的 `javap -c -p` 字节码交叉确认，不将静态证据冒充游戏内按键、点击或视觉验收。

验收对象：`build/libs/shengxian-0.3.110.jar`。

SHA256：`431ac1e6d0326ac1d00986dbd949a8c64c2231f488a184fb7e6a4bffc7e513e0`。

源码基线：`225136b`；本轮未修改玩法源码或重新打包发布产物。

## 已执行检查

| 检查 | 结果 |
| --- | --- |
| `build.ps1 -Action Test` | 219 passed，0 failed |
| `build.ps1 -Action SourceCheck` | 完整 NeoForge 源码编译通过 |
| 实际本体催蛊注入点 | 8 项通过 |
| 代表仙蛊资源和爆炸钩子 | 67 项通过 |
| 压缩 NBT 校验 | 六转 22、失败回执 22、灾劫冲击 22、蛊虫反噬 31、碎窍真元 30、可重复仙蛊回执 23，全部通过 |
| `build.ps1 -Action Verify -ModVersion 0.3.110` | 278 class，通过；内嵌 Veil 4.5.2 与固定指纹匹配 |
| 面板交付字节码检查 | 确认下述两项缺陷存在于现有 JAR |

使用 Java 21.0.13：`C:\Users\ADMIN\.jdks\jdk21-restored\jdk-21.0.13+9`。受限执行曾报 `Cannot close compiler resources`；以相同 JDK 和源码在沙箱外重跑成功，未因此修改源码。编译仍输出旧 API 的弃用/待移除提示，不能称为“零警告”。

## 阻止通过的缺陷

### P1：J 键没有接通面板入口

- `src/main/java/net/guzhenren/shengxian/client/ShengxianClientKeys.java:24` 声明 `PANEL` 并注册 J 键。
- `src/main/java/net/guzhenren/shengxian/client/ShengxianClientTick.java:26` 只消费 `OPEN`（K 键），仅构造 `QiControlScreen`。
- 全项目没有 `PANEL.consumeClick()` 或 `new AperturePanelScreen()` 调用；交付字节码相同。
- 后果：当前交付物没有执行 J 键打开新仙窍面板的逻辑，不能验收为“J 键仙窍面板可用”。
- 修复后需在匹配客户端按 J，确认实际打开面板；不能只验证按键出现在设置列表。

### P2：面板不会采用异步返回的新快照

- `src/main/java/net/guzhenren/shengxian/client/AperturePanelScreen.java:41` 的 `refresh()` 先读取已有缓存，再发送服务器快照请求。
- 服务器回包只更新 `AscensionClientState.latest`；面板没有 tick/回调同步，`render()` 也不读取新的 `latest()`，始终渲染面板持有的旧对象。
- 后果：首次打开时若缓存为空，会继续显示“尚无升仙会话”；已有会话的仙元等数据也不会随回包更新。再次点击刷新只会取上一次缓存，仍不能显示本次请求的结果。
- 对照：已有 `QiControlScreen.render()` 每帧读取 `AscensionClientState.latest()`。
- 修复后需覆盖首次打开无缓存、主动刷新、服务端余额变化和进出仙窍后的数据更新。

## 隔离服务端

脚本：`tools/acceptance-0.3.110.ps1`。复用已有 `build/test-server-0.3.95` 的依赖库和辅助模组，替换升仙为固定的 0.3.110 产物；新建世界，仅监听 `127.0.0.1:33611`，不修改真实游戏实例或存档。

正式运行目录：`build/acceptance-0.3.110-30b248b95fd0412a9b97bfcdab59afd1`。该目录保留日志、结果、世界和字节码证据。两轮分别启动同一世界、查询在线列表和仙蛊目录、执行 `save-all flush` 后正常 `stop`。**两轮均通过：SERVER_READY=YES、CATALOG_AND_SAVE=YES、CLEAN_STOP=YES、EXIT=0**，见该目录 `results.txt`。

服务端日志并非零错误：两轮均出现 `guzhenren` 命名空间的 `deleted_mod_element` 生成表引用、`fangju` 标签缺失、`nilvhuafenjie` 配方解析和 `zijingsheligu` 进度加载错误。这些日志没有阻止本轮启动/保存/关闭，但本轮没有通过去除升仙的对照运行追溯成因，不能将其排除为无关问题或宣称整合环境无异常。

脚本调试期间有两次无效试运行：一次日志文件共享失败；另一次 stdout 缓冲让脚本未观察到实际已经出现的 `Done`，只终止了核对过父子关系的自建测试服进程。两次均不计为正常关闭通过。正式脚本已改读服务端即时日志，并在第二轮开始前清空旧日志，避免误判上轮 `Done`。

## 未验收项

- 未启动匹配客户端，未执行实际 J 键、面板按钮、GUI 尺寸与视觉检查。
- 未以真实玩家跑完整普通/十绝体升仙流程，也未测试多人护道或袭击。
- 服务端重启检查没有玩家会话，不证明仙窍账本、本命蛊和玩家六转数据的游戏内持久化。
- 尚未进行本版本真实客户端进出仙窍、断线重连、死亡/重生和重启后的玩家状态验收。
- 未以游戏画面确认 Veil 后期、Photon 演出或性能。

现有两项确定的面板缺陷应先修复，再以匹配客户端完成以上交互验收；本轮没有把“编译通过”记作“面板验收通过”。

## 后续修复：0.3.111

2026-11-07 已修复以上 J 键入口和异步快照问题，并生成独立 0.3.111 产物。219 项回归、全量构建与新旧 JAR 字节码对比通过，见 [0.3.111 验证记录](verification-0.3.111.md)。本记录对 0.3.110 的不通过结论保留；客户端实机交互尚待验收。
