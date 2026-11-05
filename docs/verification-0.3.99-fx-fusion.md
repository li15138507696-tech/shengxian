# 0.3.99 两版升仙特效融合验证

日期：2026-11-04。

输入：D:\cxdownload\shengxian-0.3.94-tiger-refined-live.jar，SHA256 40fc7efc5b0bd4082fb2bfbb9aff49e577970b495792aaabb560412900288ef7。
旧特效来源：项目保留的0.3.10渲染源码/材质与 docs/ascension-ritual-effects.md；原0.3.10 JAR已缺失，不作二进制相同声明。
输出：D:\cxdownload\shengxian-0.3.99-fx-merged.jar。
SHA256：66c43f782ec893cdd01554f530a60c05a1f3e3760567514ea32f83a36eb86ba9。

## 融合内容

0.3.94原云海/三气体积/雷霆/灾劫/动态模型保留；恢复准备阵纹、碎窍球壳与碎光、纳气三色细流、三气核心、成窍光轮、失败逸散和本人水墨后期。新版独占大体积云与成功山海异象，旧层不重复捕获或释放深度目标。旧层读取真实阶段、三气权重和实际冲击，不修改判定。
近身几何跟随原25格视觉抬升；阵纹和地环保持地面，球壳/身体光带刚性平移，避免按顶点高度扭曲形状。
原 /shengxianvfx 与服务端视觉体验入口也接旧层；预览不创建真实升仙会话。本人预览保留名额，后期采集不依赖几何名额。

## 实际检查

- TDD RED：原0.3.94的renderWorld未调用旧aura，回归稳定失败。
- TDD RED：初版融合只覆盖真实会话，新增既有预览检查稳定失败；接入后通过。
- Java21/NeoForge现有本机类路径编译通过。
- 16组实际阶段/画质夹具通过；零抬升与原AscensionAuraMesh逐顶点一致；2904个地面面锚定，10398个身体面刚性抬升；渐隐、非法抬升值、地面/身体冲击环通过。
- 新增升空距离检查：横向24格、视觉升高25格的邻近来源在低性能32格内可见；本人升空后不误触16格降细分；远距仍受限。
- 检查实际字节码aura/impact/post调用、无第二套云、两种预览入口调用通过。
- ClientAscensionEffects、GrandSource、SpectacleSource的全部公开JVM描述符与底包相同。
- 逐条对比：底包470项未改，其中240项核心/服务端/网络/实体字节相同。没有移除任何底包条目，嵌入Veil、许可证和模型/音效保留。
- 24个JSON资源解析及本地program源码引用通过。
- NVIDIA GeForce RTX 5060 Laptop GPU / OpenGL3.3，12套融合GLSL实际编译/链接通过。
- 8阶段后期、中心视线安全区、Strength=0、近深度保护、全部运行uniform通过。
- 独立复审发现并修复：抬升身体距离裁剪/排序/细分；同owner换session旧冲击残留；多人挤掉本人预览名额/后期。最终限定复查无新增重要问题。

GPU日志：build/fx-fusion/gpu-43d152845f5144c391eb8e6e5cadbe68/VerifyAllFusionShaders.log、VerifyFxShaders.log。
源码和重建入口：fx-fusion/README.md。主src、主build版本及此前未提交修改均未覆盖。

## 限制

未启动Minecraft客户端/服务器；未声称真实Veil组合、多人、窗口重载或帧率验收通过。已有运行Java进程与存档未改动。
特效工坊目录校验被自动审批拦截（外部披露风险）；没有绕过，改用本机JSON、GLSL和字节码验证。