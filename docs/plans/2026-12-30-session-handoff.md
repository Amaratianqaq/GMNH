# GMNH 会话交接 · 2026-12-30 深夜

> 给新会话。用户刚要求“先停止任务，写一个交付文档给新会话”。当前最紧要的两项未完成见 §1；其余实现背景、存档损伤、DSH/CUA 环境修复见后文。
> 仓库：`F:\GMNH`（main 最新 `aa99f7c`，git 工作树 clean）。整合包：`F:\GMNH\gmnh-modpack`。
> 详细逐项记录：`gmnh-modpack/README.md` 的“2026-12-30 五项修复（含当晚主创反馈后的纠正）”及 `docs/plans/2026-12-30-development-plan.md`。这两份文档里有些“已验证”的措辞是当时的；以本交接的“已验证/未验证”标注为准。

## 1. 未完成的最后两项（用户 23:48 的请求，尚未动代码）

### 1.1 黄铜超压蒸汽熔炉仍然无法共用结构方块（最高优先）

用户原话：
> 实际上黄铜高压蒸汽熔炉还是无法共用，解决问题，我已经摆了一个简单的双共用结构，检查它

- 上一轮已把 03 的 `.where(' ', $Predicates.air())` 改成 `.where(' ', $Predicates.any())`（commit `b34f8cd`），但用户说**仍然不能共用**，并已在存档里摆了一个“简单的双共用结构”。
- 本轮只尝试“扫存档找 furnace 坐标”就被叫停：**还没有定位/检查该结构，也没改动任何代码**。运行的扫描 job 已被 kill（`pwsh-fd9fb81cd55a4234`），没有结果。
- 最新存档：`D:\Game\PCL\.minecraft\versions\GMNH-1.21.1\saves\新的世界`，最后写入约 `23:32:17`，游戏已关闭。最近改动的 region：`r.0.-1.mca`(23:32:16)、`r.0.0.mca`(23:32:10)、`r.-1.0.mca`(23:30:29)、`r.-1.-1.mca`(23:26:36)。结构可能在 `r.0.-1` / `r.0.0` 一带。
- 可复用的存档读取工具（都在 `.tmp_ref`，ignored）：
  - `read_region_map.py`：把 r.0.0 的 chunk (1,1) 解码成方块/方块实体 dump（写死坐标范围，要改）。
  - `repair_tank_region.py`：`read_region / decode_root / rebuild` 等函数（nbtlib 已装在 bundled Python）。
  - nbtlib 解析：`nbtlib.File.parse(BytesIO(zlib.decompress(payload)))`；region 头 8192 字节，每 chunk 4 字节 `(offsetSector<<8)|sectorCount`。
  - 扫描要在所有 region 的 chunk palette 中找 `gmnh:brass_overpressure_furnace` 的位置，再 dump 周边 3×3×3；必要时看 `latest.log` 有没有 pattern error。
- 相关代码：`gmnh-modpack/kubejs/startup_scripts/03_gmnh_brass_overpressure_furnace.js`
  - `rotationState($RotationState.Y_AXIS)`，3×3×3 `aisle('BBB','BBB','BBB') / aisle('BCB','B B','BHB') / aisle('BBB','BBB','BBB')`
  - `casing = blockTag(casingTag).setMinGlobalLimited(12).or(STEAM_IMPORT_ITEMS).or(STEAM_EXPORT_ITEMS).or(STEAM exact 1)`；`plainCasing` 给 `C`；`H = controller(Predicates.states(upState))`（仅 facing=UP）。
  - 改后 `' ' → any`（注释：与塔同理 wallshare）。
  - `SteamParallelMultiblockMachine` + `machine.setMaxParallels(4)`；`recipeModifier` 走 `addGraceByproduct`（`SteamParallel.recipeModifier` → `.andThen(HALVE_STEAM_EUT)` → `.andThen(byproduct)`）。
  - 同文件还有黄铜炉 steam 耗量 ×2 的补偿 `HALVE_STEAM_EUT`（`eutMultiplier(0.5)`），别误删。
- 诊断时需**先实测/读结构**，不要凭猜改。可能方向（只是假设）：共享的是 casing 还是包括 controller/hatch；两台的朝向/位置；`C` 底心 plainCasing 与另一台 27 格内空间的冲突；`H` 的 `Predicates.states(upState)`；共享时是否被某个 `canShared()` / `BlockPattern` 判失败；是否只是“成型了但不工作”（蒸汽仓/总线/并行读数）。注意我们的黄铜蒸汽输入仓已 `canShared=false`（`SteamHatchPartMachine` JavaAdapter 子类），原版 `gtceu:steam_input_hatch` 仍可共享（遗留）。
- 已有相关实机证据：2026-12-30 下午的 T5 测试：两座错位 2 层**炉泪塔**（pattern 用了 any）都 `formed=true`（A parts=3、B parts=1）；**黄铜炉的 wallshare 从未在改动后验证过**，只做过 `air→any` 改动。

### 1.2 结构检测工具：希望不打开机器 UI + 高亮问题方块边框

用户原话：
> 结构检测工具能不能不打开主机就输出，并且用高亮边框显示问题方块位置

现状（commit `b34f8cd` 之后已经实机可用）：
- 文件：`gmnh-modpack/kubejs/server_scripts/gmnh_structure_detector.js`（server script），物品在 `07_gmnh_structure_detector.js`。
- 右键未成型控制器 → 聊天栏：错误坐标/当前方块/接受候选（最多 12 个）。实测通过（用 CUA 造了一个未成型控制器并右键，聊天有输出）。
- **但现在仍会同时打开机器 UI**。建议在输出完聊天后调用 `event.cancel()`（KubeJS 的 BlockRightClickedKubeEvent 实现 KubeEvent，`event.cancel()` 可能有；之前对 leftClicked 用过，cancel 会抛内部 EventExit 立即退出 handler → **所有要执行的代码必须写在 cancel 之前**）。还没试过；要确认 cancel 阻不阻止机器 UI，若 `event.cancel()` 不行需想别的入口（Item use? 自定义网络？）。
- **高亮边框还没做**。可选实现：服务器 `ServerLevel.sendParticles` 沿问题方块 12 条边撒 dust 粒子 3~5 秒（`ServerEvents.tick` 循环或 KubeJS schedule），或别的可视方案。需要视觉验证时按 AGENTS 分工留主创。

## 2. 今天已实现的内容与验证状态

### 已验证（日志/数值/实机）
- **蒸汽耗量×2 bug（第 4 项）**：GTCEu 7.0.2 `SteamEnergyRecipeHandler` 用 `EnergyStack.EMPTY(0,1)` 做 reduce 初值，amperage 也相加 → totalEU×2；4 并行实测 112 mB/t。修复：塔(04)与炉(03)在 `SteamParallel.recipeModifier` 后追加 `ModifierFunction.builder().eutMultiplier(0.5).build()`。实测 2 层塔 28 mB/t，240s 出 `2× gmnh:grace_ingot_sc1`。**这个有效。**
- **炉泪塔层数/并行（用户 23:00 定稿）**：`MAX_LAYERS=5`（含最底层），并行 = `max(1,min(4, layers-1))` → 2层=1并行、3=2、4=3、5=4。`aisleRepeatable(0, MAX_LAYERS-2)` → 总层数2~5。**基于改了 04 与 tooltip；只做了 node check，没重新实机跑层数并行。** 用户原话：“每一层空闲十字结构加一并行，最底部一层不计入并行加成，最低1并行：加上底部2层，此后每加1层多一并行，最高5层（加上底层），4并行”。
- **炉泪塔共用结构砖**：04 的 pattern 空位 `air→any`；之前 T5 两座错位 2 层塔都可成型。用户后来的四向四塔共 5 层(y97~y101)，旧规则 max4 时 y101 输出总线不在结构→“成型不工作”；按 5 层新规则合法。但**之后该区因崩溃丢 BE，需重建**。
- **结构检测工具**：可用了（chat 输出）。修过的坑见 §5。
- **黄铜蒸汽输入仓不可共享**：`06_gmnh_brass_steam_parts.js` 用 Rhino `JavaAdapter` 手工准备 IdFunctionObject 并 `jaIdFn($SteamHatchPartMachine,{canShared:()=>false},info,[])` 得到匿名子类；实测黄铜 hatch `canShared=false`。**原版 `gtceu:steam_input_hatch` 的 supplier 替换没做成（postInit 时机已过），vanilla hatch 仍可共享——遗留。** 输入/输出总线按 GTCEu 默认仍可共享。
- **空 creative tank 拆除崩溃护栏**：`client_scripts/gmnh_tank_break_guard.js`。客户端 `BlockEvents.leftClicked`：`machine.getStored()`（空罐在客户端返回 **null**，要当空）→ 提示 → `event.cancel()`。实测：未处理时左键空 creative tank 2~3 秒后 `Cannot encode empty FluidStack` 崩；加 cancel 后同一点击不崩（进程存活）。**提示必须在 cancel 前**（cancel 抛 EventExit 立刻退出）。只防客户端左键手动拆；`/setblock ... air` 等其它途径不覆盖。
- **空罐崩溃（GTCEu 7.0.2 issue #3710）**：`QuantumTankMachine.saveCustomPersistedData` 对 `stored` 无条件 `save()`；空 `FluidStack` 抛 `Cannot encode empty FluidStack`。`CreativeTankMachine extends QuantumTankMachine` 同样中招。`crash-reports` 有 23:17、23:21、23:22 等多次。

### 已实现，但**未完成的视觉确认**
- **第1项透明**：黄铜 3 个蒸汽部件从 `workableCasingModel` 改静态 `builder.model(init)` + `removeModelProperty(RecipeLogic.STATUS_PROPERTY)`（KJS steam builder 默认先加了 `workableSteamHullModel` 的 status 属性）。曾测 `hatchRenderStateHasStatus=false`。之后 06 又改成自定义 model initializer（为 replaceable）；该最后版本没有再测 hasStatus。
- **第5项纹理兼容（replaceable_textures）**：已删除上一版错误注册的 3 个 `hp_gmnh_grace_tower_steam_*` 塔专用部件（9 个文件）。改 GTCEu 原生机制：04 控制器 `sidedWorkableCasingModel('gmnh:block/grace_tower_brick', overlay)`；新增 `textures/block/grace_tower_brick/{bottom,top,side}.png`；黄铜 3 个 part 用 `builder.model((ctx,prov,mb)=>{ mb.forAllStatesModels(state→prov.models().getExistingFile(RL)); mb.addReplaceableTextures('bottom','top','side') })`；底模 `gmnh:block/machines/brass_steam_part_template` 是把 GTCEu cube_all/sided 的 `all` 拆成 bottom/top/side（overlay 不变）。`replaceable_textures` 不能写在静态 JSON 里（那是给 vanilla loader 的，MachineModelLoader 才读 MachineModelBuilder 的集合）。启动无缺失模型，但**没人视觉确认过**。
- **层数→并行新规则**、**黄铜炉 wallshare**、**检测工具不打开 UI + 高亮**都尚未完成/未实机确认（见 §1）。

## 3. Git 提交（都在 main，已 push origin git@github.com:Amaratianqaq/GMNH.git）

- `2f10378` 首版五项修复（其中塔专用部件、若干理解是错的）
- `db344b3` 检测工具中英文名
- `c3b6766` 纠正：删塔专用部件→replaceable；黄铜 hatch canShared；结构检测器若干修
- `b34f8cd` 黄铜炉 `air→any`；塔 5层/并行层数-1；检测器实机修复
- `aa99f7c` 空 creative tank 客户端拆除护栏
- 工作树 clean，`main = aa99f7c`。**9 小时里多轮更新 README/plan/design-overview 2.30 等。**

## 4. 存档损伤与修复（务必先读）

- 多次 `Cannot encode empty FluidStack` 崩溃导致 chunk 的 **BlockEntity 大面积丢失**（只有方块状态、没有 BE）。崩溃后存档 parse 显示 chunk(1,1) 的 `block_entities` 只剩 2 个；4 塔控制器坐标 `getBlockEntity` 返回 null。**没有找到崩溃前备份；`level.dat_old` 不是 chunk 备份。**
- 已离线编辑 region 移除**两个幽灵 creative_tank**：`(31,100,29)` 与 `(1,71,4)` → `minecraft:air`。修复脚本 `.tmp_ref/repair_tank_region.py`；备份 `F:\GMNH\.backups\2026-12-30_before_tank_repair_r.0.0.mca`。此后日志中 `Cannot encode empty FluidStack` 暂消。注意修复后 tank 曾反复“回来”（原因未明，怀疑直接跑游戏/缓存/旧 chunk 覆盖）；每次要重新查存档当前状态。
- 用户后来还在世界放过别的 creative tank（`(26,97,20)` 等）。**不要为了测试乱拆空罐**；客户端护栏只手动左键。
- `y100` 区原四向四塔与旧测试结构大量缺 BE，是废的结构，要重建。测试时曾在 `(31,130,31)` 放控制器/creative_tank 并 tp 到 `(31.5,131,28.5)`；`31,130,31` 可能还残留 creative tank。最新存档区 `(26,97,20)` 有 creative tank。
- `.tmp_ref` 是 ignored 的临时研究目录（GTCEu source zip、assets、各种脚本）：`read_region_map.py`、`repair_tank_region.py`、`gtm-7.0.2-source.zip`、`quickplay_gmnh.bat`。`referrance/gtlcore-1.2.3.4-fix1.jar` 也是参考（ignored）。
- 跑游戏：`F:\GMNH\.tmp_ref\quickplay_gmnh.bat`（来自 `C:\Users\lenovo\Desktop\PCL\LatestLaunch.bat` 加 `--quickPlaySingleplayer "新的世界"`）；`Start-Process cmd.exe '/c ...' -WindowStyle Hidden`；约 70–90 秒进世界。游戏启动偶发 FML early-window NPE（`FMLConfig.getConfigValue` null）——重试即好。
- 测试实例：`D:\Game\PCL\.minecraft\versions\GMNH-1.21.1`；把仓库 `gmnh-modpack\kubejs\*` 同步到实例 `kubejs\`。改 startup 要重启，server scripts 可以 `/reload`（KubeJS 重载要几秒，等看到 “Server resource reload complete!” 再操作），client_scripts 要重启（`/reload` 是否重载 client 未确认）。
- 临时 server script 放 `kubejs/server_scripts/gmnh_autotest.js`，用完删。**别留**。曾用 `PlayerEvents.tick` tick 计数自动 setblock/data modify/kick 配方等。quickplay 窗口曾失焦自动暂停（单人游戏会 pause）；临时把 options.txt `pauseOnLostFocus` 改 false 再恢复（保持 CRLF，用字节替换；曾因 UTF-8 写回导致 FML 启动 NPE 的假象）。

## 5. 关键坑 / API（都踩过，省新会话时间）

- **KubeJS 2101.7.1 `BlockEvents.rightClicked`**：`event.item` 实测不是 null（不是最初以为的；别 rely 它，用 `event.player.getItemInHand(event.hand)`）。
- **Rhino Java boolean truthiness**：`if (event.block.level.isClientSide) return` 会把整个 handler 提前 return（值打印出来是 "false" 但 if truthy）→ 检测工具曾因此永远不触发。server script 的这个事件只在 Server thread 来，**不要写 isClientSide 判断**，或显式比较 `=== true`。
- **Rhino 块内 `const` 重声明**：在 try/loop 等嵌套块里 const 多次调用会 `redeclaration of var ok`；回调/循环里一律 `let`（函数顶层 const 似乎 OK）。循环里 `var` 也有坑（之前）。
- **GTCEu 7.0.2 `MultiblockState` 没有 `getError()`**，是 public field `state.error`；`PatternError` 有 getPos/getCandidates/getErrorInfo；`state.getWorld()` 有。
- **`event.cancel()`**：KubeJS 的 cancel 会抛内部 EventExit 立即退出 handler，**提示/后续代码要写在 cancel 之前**。`leftClicked` cancel 实测能让空罐拆时不崩（方块仍可能消失）。rightClicked cancel 能否阻断机器 UI 尚未测。
- **GTCEu 7.0.2 `QuantumTankMachine.getStored()` 在客户端空罐返回 null**（不是 FluidStack.EMPTY）。
- **JavaAdapter**（Rhino）：KubeJS 没把 `JavaAdapter` 注入脚本全局，直接引用 `ReferenceError`。我们手写安装：new JavaAdapter()、`new IdFunctionObject(ja,'JavaAdapter',1,'JavaAdapter',1,scope)`，然后**把 idFn 当 JS 函数调用** `jaIdFn($SteamHatchPartMachine,{canShared:()=>false},info,[])`（第4个参数必须放 `[]` 占位 varargs）。不要试 `JavaAdapter.init`/反射（caller-sensitive 各种失败）；保存为 `06_gmnh_brass_steam_parts.js` 的最终代码可抄。
- **KubeJS 的 `BlockEvents.rightClicked` in server_scripts** 是服务端触发（`[KubeJS Server] Server thread`）；`cua.getCapabilities()` 现在 `systemInput:true`（见 §6）。
- **GTCEu 7.0.2 steam**：`SteamEnergyRecipeHandler` double steam bug（PR #3575 未进 7.0.2），修法见上；`WorkableMultiblockMachine.notifyStatusChanged` 会给 part setRenderState → 7.0.2 renderState identity 查找问题（透明 bug）；steam builder 默认带 `recipe_logic_status` modelProperty，换模型后要 `removeModelProperty`。
- **KubeJS `BlockEvents.leftClicked`** 的 event 在 client_scripts 中才有效。
- `GTMachines` 类实际包名 `com.gregtechceu.gtceu.data.machine.GTMachines`；`MachineDefinition.setMachineSupplier(...)` public。`GTMachineModels` 在 `com.gregtechceu.gtceu.data.model.GTMachineModels`。
- 调试 CUA 时选窗口：`ApplicationFrameHost/Nahimic` 那个窗口 `getScreenshot` 会 NATIVE_OPERATION 0x80070057（不是好测试对象）；DSH NEXT 窗口 screenshot 正常。
- 命令/输出乱码：KubeJS console.log 中文在 latest.log 是 GBK 字节；PowerShell `Get-Content` 默认可能按错误编码显示。用 Python 读 bytes `.decode('gbk')` 看真实中文。

## 6. DSH / CUA 环境现状（非仓库改动，均未动 Windows 注册表）

今天为修“应用投屏无法显示 / CUA 鼠标不能出窗口”，做了以下系统级（文件级）改动并验证：

- **app-cast helper 启动崩溃已修**：根因是 `MSVCP140.dll` 14.14.26405.0（System32，旧）→ `dsh-app-cast-helper.exe` 0xc0000005（Windows 事件日志有 Application Error）。从本机 Microsoft Office 的 x64 目录复制 VC 运行时 14.51 到 helper 同目录（app-local）：`...\resources\app.asar.unpacked\node_modules\@deepseek-ai\dsh-app-cast\native\bin\win32-x64\`（msvcp140*.dll、vcruntime140*.dll、concrt140.dll）。**没改 System32、没装 redist、没写注册表。** 原 helper 目录备份 `F:\GMNH\.backups\dsh-app-cast-native-20261230`。之后 helper `--help` 不再立即崩（会等待 stdin）。
- **但真实预览仍害 DSH 重启**：DLL 修好后，23:40 与 23:44 两次 window screenshot 后几秒 DSH 出现 `run.previous-unclean` 重启（web URL 53473→55463）；23:44 有 `cua` NATIVE_OPERATION 失败记录后 4 秒重启。Windows 事件日志查不到 DSH 主进程崩溃。因此**目前 `blockPreview: true` = “显示实时预览”关闭**：之后 screenshot DSH NEXT 窗口返回 1680x1003 成功，DSH 未重启、URL 保持 55463。预览仍未真正可用；不要贸然改成 false，否则可能再次中断。
- **系统输入已打开**：`C:\Users\lenovo\.dsh\profiles\desktop\cordis.patch.yml` 的 `ui-cua` config 加了 `blockSystemInput: false`（默认 true=禁止），另加 `blockPreview: true`。改后热加载，`cua.getCapabilities()` 返回 **`systemInput: true`**（重启后仍 true）。要实际用系统指针/键盘时，必须对那次操作传 `useSystemInput: true`；`requireSystemInputApproval` 默认 true → 首次可能会弹授权，点允许/按提示。未触发过系统输入操作（没实际用系统鼠标）。
- 备份：`F:\GMNH\.backups\dsh-profile-cordis.patch.before-systeminput-20261230.yml`、`...before-blockpreview...yml`。
- DSH 版本 `0.3.0-rc.2`（DSH NEXT 2.0.28-next / Electron 44.11.5）。
- `previous-unclean` 在 12-26~12-30 几乎每天一次，所以它不是全新现象；但 15:44 的失败 screenshot→4秒重启 强烈时间相关。
- **PTC `cua` 变量/窗口句柄每次 DSH 重启/新 turn 会变**：每次先 `await cua.getCapabilities()`，重新 `listApps/getApp/getWindows/getWindow`。`cua_run_code` 的 env 会丢变量。

## 7. 下一步建议（新会话第一个小时）

1. 读本文件 + `gmnh-modpack/README.md` 的 12-30 段 + latest git log。
2. **先查黄铜炉双共用结构**：写一个快速 NBT 扫描（只扫最近改动 region / 逐 chunk decode palette 找 `gmnh_brass_overpressure_furnace`），拿到两个 controller 坐标与周围 3×3×3/27 格实际方块；判断是哪一步 GTCEu pattern 没匹配/是否已成型但 recipe IDLE。再决定改 03。
3. 给检测工具加“不打开 UI + 高亮”：记住 cancel 会立即退出 handler → 先发消息/生成高亮数据，再 cancel。高亮未做，先设计（建议 server 粒子边框，几秒循环；或别的）。
4. 若需 CUA 实机：systemInput 已 true、preview 已关，重新获 handle；避免挑 ApplicationFrameHost 窗口；别误把 blockPreview 打开。
5. 跑测试后清理实例里的临时 `gmnh_autotest*.js`、`.tmp_ref` 可留。commit/push（当前 remote main = aa99f7c；交接文档的 commit 会紧跟其后）。
